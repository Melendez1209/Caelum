namespace Caelum.Services;

/// <summary>
///     One row of the shell search suggestions: an exam, a session whose title matched, or a session
///     holding a message that matched.
/// </summary>
/// <param name="Title">Display title.</param>
/// <param name="Subtitle">
///     Secondary line, such as the exam dates, the session's last activity or a quote of the
///     matching message.
/// </param>
/// <param name="Id">Exam id or session id.</param>
/// <param name="IsSession">Whether the row opens a chat session rather than an exam.</param>
/// <param name="MessageId">The chat message to scroll to, or zero for an exam or a title hit.</param>
public sealed record SearchEntry(
    string Title,
    string Subtitle,
    long Id,
    bool IsSession,
    long MessageId = 0);