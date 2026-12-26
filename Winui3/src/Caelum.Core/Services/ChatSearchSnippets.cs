namespace Caelum.Core.Services;

/// <summary>
///     Builds the short excerpt the shell search shows beside a chat session when the hit is inside
///     a message rather than in its title, so the student can see why the row matched.
/// </summary>
public static class ChatSearchSnippets
{
    /// <summary>How many characters the excerpt carries before it is cut short.</summary>
    private const int DefaultLength = 72;

    /// <summary>
    ///     The text around the first occurrence of the query, with the message's line breaks
    ///     collapsed and an ellipsis at whichever end was cut. An empty string comes back when the
    ///     message holds nothing but whitespace.
    /// </summary>
    public static string Create(string content, string query, int length = DefaultLength)
    {
        ArgumentNullException.ThrowIfNull(content);
        ArgumentNullException.ThrowIfNull(query);

        if (length <= 0) return string.Empty;

        // Collapse the line breaks so the excerpt stays on the one line the suggestion row allows
        var flat = string.Join(
            " ",
            content.Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries));

        if (flat.Length == 0) return string.Empty;

        // A query longer than the window would otherwise push the match out of view
        var window = Math.Max(length, query.Length);

        var index = flat.IndexOf(query, StringComparison.CurrentCultureIgnoreCase);

        if (index < 0) return Cut(flat, 0, Math.Min(window, flat.Length));

        // Centre the match, then pull the window back in when it runs off either end
        var start = Math.Max(0, index - (window - query.Length) / 2);
        var end = Math.Min(flat.Length, start + window);

        start = Math.Max(0, end - window);

        return Cut(flat, start, end);
    }

    /// <summary>Cuts a window out of the text and marks whichever end it fell short of.</summary>
    private static string Cut(string text, int start, int end)
    {
        var snippet = text[start..end].Trim();

        var prefix = start > 0 ? "…" : string.Empty;
        var suffix = end < text.Length ? "…" : string.Empty;

        return prefix + snippet + suffix;
    }
}