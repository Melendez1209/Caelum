namespace Caelum.Services;

/// <summary>
///     Tells the assistant page which message to scroll to when it opens from a search hit. The
///     session itself is already current by the time the page is navigated to, so only the message
///     needs carrying across.
/// </summary>
/// <param name="MessageId">The message to scroll to, or zero to stay at the newest turn.</param>
public sealed record ChatMessageTarget(long MessageId);