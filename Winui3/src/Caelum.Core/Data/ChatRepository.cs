using Microsoft.EntityFrameworkCore;

namespace Caelum.Core.Data;

/// <summary>Access to the assistant's saved conversations and their messages.</summary>
public interface IChatRepository
{
    /// <summary>Raised after any write so observers can reload.</summary>
    event EventHandler? Changed;

    /// <summary>Every session, most recently active first.</summary>
    Task<IReadOnlyList<ChatSession>> GetSessionsAsync(CancellationToken cancellationToken = default);

    /// <summary>A single session, or <see langword="null" /> when the id is unknown.</summary>
    Task<ChatSession?> GetSessionAsync(long sessionId, CancellationToken cancellationToken = default);

    /// <summary>Inserts a session and returns the generated id.</summary>
    Task<long> InsertSessionAsync(ChatSession session, CancellationToken cancellationToken = default);

    /// <summary>Renames a session.</summary>
    Task RenameSessionAsync(long sessionId, string title, CancellationToken cancellationToken = default);

    /// <summary>Deletes a session, cascading to its messages.</summary>
    Task DeleteSessionAsync(long sessionId, CancellationToken cancellationToken = default);

    /// <summary>Every message of a session, oldest first.</summary>
    Task<IReadOnlyList<ChatMessage>> GetMessagesAsync(long sessionId, CancellationToken cancellationToken = default);

    /// <summary>
    ///     Every message whose text holds the query, newest first, capped so a query matching a large
    ///     part of the transcript cannot pull the whole table into memory.
    /// </summary>
    Task<IReadOnlyList<ChatMessage>> FindMessagesAsync(
        string query,
        CancellationToken cancellationToken = default);

    /// <summary>Appends a message to a session.</summary>
    Task InsertMessageAsync(ChatMessage message, CancellationToken cancellationToken = default);

    /// <summary>Moves a session's activity time forward.</summary>
    Task TouchSessionAsync(long sessionId, long updatedAt, CancellationToken cancellationToken = default);
}

/// <summary>
///     The assistant's conversations and messages. Every operation runs through the context's gate,
///     because the repositories share one <see cref="CaelumDbContext" />.
/// </summary>
/// <inheritdoc />
public sealed class ChatRepository(CaelumDbContext context) : IChatRepository
{
    /// <summary>How many matching messages a search reads at most.</summary>
    private const int MessageSearchLimit = 200;

    /// <inheritdoc />
    public event EventHandler? Changed;

    /// <inheritdoc />
    public async Task<IReadOnlyList<ChatSession>> GetSessionsAsync(
        CancellationToken cancellationToken = default)
    {
        return await context.Gate.RunAsync(
                () => context.ChatSessions
                    .AsNoTracking()
                    .OrderByDescending(session => session.UpdatedAt)
                    .ThenByDescending(session => session.Id)
                    .ToListAsync(cancellationToken),
                cancellationToken)
            .ConfigureAwait(false);
    }

    /// <inheritdoc />
    public Task<ChatSession?> GetSessionAsync(long sessionId, CancellationToken cancellationToken = default)
    {
        return context.Gate.RunAsync(
            () => context.ChatSessions
                .AsNoTracking()
                .FirstOrDefaultAsync(session => session.Id == sessionId, cancellationToken),
            cancellationToken);
    }

    /// <inheritdoc />
    public async Task<long> InsertSessionAsync(
        ChatSession session,
        CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(session);

        return await context.Gate.RunAsync(
            async () =>
            {
                context.ChatSessions.Add(session);
                await context.SaveChangesAsync(cancellationToken).ConfigureAwait(false);

                RaiseChanged();

                return session.Id;
            },
            cancellationToken).ConfigureAwait(false);
    }

    /// <inheritdoc />
    public Task RenameSessionAsync(
        long sessionId,
        string title,
        CancellationToken cancellationToken = default)
    {
        return context.Gate.RunAsync(
            async () =>
            {
                await context.ChatSessions
                    .Where(session => session.Id == sessionId)
                    .ExecuteUpdateAsync(
                        setters => setters.SetProperty(session => session.Title, title),
                        cancellationToken)
                    .ConfigureAwait(false);

                RaiseChanged();
            },
            cancellationToken);
    }

    /// <inheritdoc />
    public Task DeleteSessionAsync(long sessionId, CancellationToken cancellationToken = default)
    {
        return context.Gate.RunAsync(
            async () =>
            {
                // The cascade configured on the relationship removes the messages with the session
                await context.ChatSessions
                    .Where(session => session.Id == sessionId)
                    .ExecuteDeleteAsync(cancellationToken)
                    .ConfigureAwait(false);

                RaiseChanged();
            },
            cancellationToken);
    }

    /// <inheritdoc />
    public async Task<IReadOnlyList<ChatMessage>> GetMessagesAsync(
        long sessionId,
        CancellationToken cancellationToken = default)
    {
        return await context.Gate.RunAsync(
                () => context.ChatMessages
                    .AsNoTracking()
                    .Where(message => message.SessionId == sessionId)
                    .OrderBy(message => message.Id)
                    .ToListAsync(cancellationToken),
                cancellationToken)
            .ConfigureAwait(false);
    }

    /// <inheritdoc />
    public async Task<IReadOnlyList<ChatMessage>> FindMessagesAsync(
        string query,
        CancellationToken cancellationToken = default)
    {
        // An empty needle would match every message, which is never what the caller wants
        ArgumentException.ThrowIfNullOrWhiteSpace(query);

        // The context replaces SQLite's ASCII-only lower() with the runtime one, so folding the
        // needle here and the column there puts both sides on the same rules
        var needle = query.ToLowerInvariant();

        return await context.Gate.RunAsync(
                () => context.ChatMessages
                    .AsNoTracking()
                    .Where(message => message.Content.ToLower().Contains(needle))
                    .OrderByDescending(message => message.Id)
                    .Take(MessageSearchLimit)
                    .ToListAsync(cancellationToken),
                cancellationToken)
            .ConfigureAwait(false);
    }

    /// <inheritdoc />
    public Task InsertMessageAsync(ChatMessage message, CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(message);

        return context.Gate.RunAsync(
            async () =>
            {
                context.ChatMessages.Add(message);
                await context.SaveChangesAsync(cancellationToken).ConfigureAwait(false);

                RaiseChanged();
            },
            cancellationToken);
    }

    /// <inheritdoc />
    public Task TouchSessionAsync(
        long sessionId,
        long updatedAt,
        CancellationToken cancellationToken = default)
    {
        return context.Gate.RunAsync(
            async () =>
            {
                await context.ChatSessions
                    .Where(session => session.Id == sessionId)
                    .ExecuteUpdateAsync(
                        setters => setters.SetProperty(session => session.UpdatedAt, updatedAt),
                        cancellationToken)
                    .ConfigureAwait(false);

                RaiseChanged();
            },
            cancellationToken);
    }

    private void RaiseChanged()
    {
        Changed?.Invoke(this, EventArgs.Empty);
    }
}
