using System.Text;
using Caelum.Core.Data;
using Caelum.Core.Domain;
using Caelum.Core.Localization;

namespace Caelum.Core.Services;

/// <summary>
///     The model behind the assistant. Reads the stored provider configuration and the API key from
///     the secret store, then sends the conversation to an OpenAI compatible endpoint.
/// </summary>
public sealed class LlmService(
    SettingsService settings,
    ISecretStore secrets,
    OpenAiCompatibleLlmClient? client = null) : IDisposable
{
    /// <summary>Key the API key is stored under in the secret store.</summary>
    public const string ApiKeySlot = "llm_api_key";

    /// <summary>How many conversation turns are sent, counting from the most recent.</summary>
    private const int MaxHistoryMessages = 20;

    private readonly OpenAiCompatibleLlmClient _client = client ?? new();
    private readonly StringLocalizer _strings = new();

    /// <summary>Whether a provider, key, base URL and model are all present.</summary>
    public bool IsConfigured
    {
        get
        {
            var current = settings.Current;
            var option = (LlmProviderOption)current.LlmProviderValue;

            if (option == LlmProviderOption.None) return false;
            if (string.IsNullOrWhiteSpace(ReadApiKey())) return false;

            var baseUrl = ResolveBaseUrl(option, current.LlmBaseUrl);
            var model = ResolveModel(option, current.LlmModel);

            return !string.IsNullOrWhiteSpace(baseUrl) && !string.IsNullOrWhiteSpace(model);
        }
    }

    /// <summary>Stores or clears the API key. An empty value removes it.</summary>
    public void SetApiKey(string? apiKey)
    {
        if (string.IsNullOrWhiteSpace(apiKey))
            secrets.Delete(ApiKeySlot);
        else
            secrets.Write(ApiKeySlot, apiKey.Trim());
    }

    /// <summary>
    ///     Sends the conversation and streams the reply through <paramref name="progress" />. The
    ///     system prompt, the optional exam context and the most recent turns are prepended by this
    ///     method.
    /// </summary>
    public async Task<LlmResult> CompleteAsync(
        IReadOnlyList<LlmMessage> history,
        string? context = null,
        IProgress<string>? progress = null,
        CancellationToken cancellationToken = default)
    {
        var current = settings.Current;
        var option = (LlmProviderOption)current.LlmProviderValue;

        if (option == LlmProviderOption.None)
            return LlmResult.Failure(LlmErrorKind.NotConfigured);

        var apiKey = ReadApiKey();

        if (string.IsNullOrWhiteSpace(apiKey))
            return LlmResult.Failure(LlmErrorKind.NotConfigured);

        var baseUrl = ResolveBaseUrl(option, current.LlmBaseUrl);
        var model = ResolveModel(option, current.LlmModel);

        if (string.IsNullOrWhiteSpace(baseUrl) || string.IsNullOrWhiteSpace(model))
            return LlmResult.Failure(LlmErrorKind.NotConfigured);

        // The role and the exam data go with every request. The history is trimmed to the most
        // recent turns, so a prompt sent only once would fall out of the window in a long session.
        var messages = new List<LlmMessage>
        {
            new("system", _strings.Get("llm_system_prompt"))
        };

        // The exam data is supplied by the app, so it is labelled as data and kept out of the
        // conversation history the student sees
        if (!string.IsNullOrWhiteSpace(context))
            messages.Add(new("system", _strings.Get("llm_exam_context_lead") + "\n\n" + context));

        messages.AddRange(history.TakeLast(MaxHistoryMessages));

        return await _client
            .CompleteAsync(baseUrl, apiKey, model, messages, progress: progress, cancellationToken: cancellationToken)
            .ConfigureAwait(false);
    }

    /// <summary>
    ///     Tests the configuration currently typed into settings, without saving it first. The key
    ///     falls back to the stored one when the caller passes an empty value.
    /// </summary>
    public async Task<LlmResult> TestConnectionAsync(
        string baseUrl,
        string model,
        string? apiKey = null,
        CancellationToken cancellationToken = default)
    {
        var key = string.IsNullOrWhiteSpace(apiKey) ? ReadApiKey() : apiKey.Trim();

        if (string.IsNullOrWhiteSpace(baseUrl) || string.IsNullOrWhiteSpace(model) || string.IsNullOrWhiteSpace(key))
            return LlmResult.Failure(LlmErrorKind.NotConfigured);

        return await _client
            .TestConnectionAsync(baseUrl, key, model, cancellationToken)
            .ConfigureAwait(false);
    }

    /// <summary>How much of a conversation the title prompt carries, keeping the request small.</summary>
    private const int MaxTitleTranscriptCharacters = 4000;

    /// <summary>How many characters a generated title may carry.</summary>
    private const int MaxTitleLength = 40;

    /// <summary>
    ///     Tokens a title request may use. A reasoning model can spend a small budget before it gets
    ///     round to writing the title, which comes back as an empty answer rather than an error.
    /// </summary>
    private const int TitleMaxTokens = 512;

    /// <summary>
    ///     Asks the model for a short title that summarises the first message of a new session.
    /// </summary>
    public Task<LlmResult> GenerateTitleAsync(
        string firstMessage,
        CancellationToken cancellationToken = default) =>
        RequestTitleAsync(_strings.Format("llm_title_prompt", firstMessage), cancellationToken);

    /// <summary>Asks the model to summarise a whole conversation into a short title.</summary>
    public async Task<LlmResult> GenerateTitleAsync(
        IReadOnlyList<ChatMessage> conversation,
        CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(conversation);

        var transcript = BuildTranscript(conversation);

        if (transcript.Length == 0)
            return LlmResult.Failure(LlmErrorKind.Unknown, "The conversation holds no text to summarise.");

        return await RequestTitleAsync(
            _strings.Format("llm_title_prompt_conversation", transcript),
            cancellationToken).ConfigureAwait(false);
    }

    /// <summary>Sends one title prompt and trims the answer to a single short line.</summary>
    private async Task<LlmResult> RequestTitleAsync(string prompt, CancellationToken cancellationToken)
    {
        var current = settings.Current;
        var option = (LlmProviderOption)current.LlmProviderValue;

        if (option == LlmProviderOption.None) return LlmResult.Failure(LlmErrorKind.NotConfigured);

        var apiKey = ReadApiKey();

        if (string.IsNullOrWhiteSpace(apiKey)) return LlmResult.Failure(LlmErrorKind.NotConfigured);

        var baseUrl = ResolveBaseUrl(option, current.LlmBaseUrl);
        var model = ResolveModel(option, current.LlmModel);

        if (string.IsNullOrWhiteSpace(baseUrl) || string.IsNullOrWhiteSpace(model))
            return LlmResult.Failure(LlmErrorKind.NotConfigured);

        var result = await _client
            .CompleteAsync(
                baseUrl,
                apiKey,
                model,
                [new LlmMessage("user", prompt)],
                stream: false,
                maxTokens: TitleMaxTokens,
                cancellationToken: cancellationToken)
            .ConfigureAwait(false);

        if (!result.IsSuccess) return result;

        var title = result.Content.Trim();

        // An empty answer is a failure the caller can act on, not a title it can save
        if (title.Length == 0)
            return LlmResult.Failure(
                LlmErrorKind.Unknown,
                "The model returned an empty title.",
                result.Content);

        // Keep the title on one line and inside the column's reach
        var firstLine = title.Split('\n')[0].Trim();

        return LlmResult.Success(
            firstLine.Length > MaxTitleLength ? firstLine[..MaxTitleLength] : firstLine);
    }

    /// <summary>
    ///     Flattens a conversation into the plain text the title prompt carries, stopping once the
    ///     budget is spent so a long session cannot make the request unwieldy.
    /// </summary>
    private static string BuildTranscript(IReadOnlyList<ChatMessage> conversation)
    {
        var builder = new StringBuilder();

        foreach (var message in conversation)
        {
            if (string.IsNullOrWhiteSpace(message.Content)) continue;

            if (builder.Length > 0) builder.AppendLine();

            builder.Append(message.Role).Append(": ").Append(message.Content.Trim());

            if (builder.Length >= MaxTitleTranscriptCharacters) break;
        }

        var transcript = builder.ToString();

        return transcript.Length > MaxTitleTranscriptCharacters
            ? transcript[..MaxTitleTranscriptCharacters]
            : transcript;
    }

    private string? ReadApiKey() => secrets.Read(ApiKeySlot);

    private static string ResolveBaseUrl(LlmProviderOption option, string stored)
    {
        if (!string.IsNullOrWhiteSpace(stored)) return stored.Trim();

        return LlmProviderPresets.Find(option)?.DefaultBaseUrl ?? string.Empty;
    }

    private static string ResolveModel(LlmProviderOption option, string stored)
    {
        if (!string.IsNullOrWhiteSpace(stored)) return stored.Trim();

        return LlmProviderPresets.Find(option)?.DefaultModel ?? string.Empty;
    }

    /// <inheritdoc />
    public void Dispose() => _client.Dispose();
}
