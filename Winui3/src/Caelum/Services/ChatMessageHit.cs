using Caelum.Core.Data;

namespace Caelum.Services;

/// <summary>
///     A session and the newest message of it that matched a search query. The shell search shows
///     one row per session, so the message travels alongside the session it belongs to.
/// </summary>
/// <param name="Session">The session the message belongs to.</param>
/// <param name="Message">The newest message of the session holding the query.</param>
public sealed record ChatMessageHit(ChatSession Session, ChatMessage Message);