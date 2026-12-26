using Caelum.Core.Data;
using Microsoft.Data.Sqlite;
using Xunit;

namespace Caelum.Core.Tests;

/// <summary>
///     Exercises the assistant's session and message storage against a real SQLite database, so the
///     cascade and the ordering the chat page relies on are verified.
/// </summary>
public sealed class ChatRepositoryTests : IAsyncLifetime
{
    private CaelumDbContext _context = null!;
    private SqliteConnection _keepAlive = null!;
    private ChatRepository _repository = null!;

    /// <inheritdoc />
    public async Task InitializeAsync()
    {
        _keepAlive = new SqliteConnection(new SqliteConnectionStringBuilder
        {
            DataSource = $"caelum-test-{Guid.NewGuid():N}",
            Mode = SqliteOpenMode.Memory,
            Cache = SqliteCacheMode.Shared
        }.ToString());

        await _keepAlive.OpenAsync();

        _context = CaelumDatabase.CreateContextFor(_keepAlive.ConnectionString);
        await _context.Database.EnsureCreatedAsync();

        _repository = new ChatRepository(_context);
    }

    /// <inheritdoc />
    public async Task DisposeAsync()
    {
        await _context.DisposeAsync();
        await _keepAlive.DisposeAsync();
    }

    [Fact]
    public async Task InsertingASessionAndMessagesRoundTrips()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "First", CreatedAt = 1_000, UpdatedAt = 2_000 });

        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = sessionId, Role = "user", Content = "Hi", CreatedAt = 1_500 });

        var session = await _repository.GetSessionAsync(sessionId);

        Assert.NotNull(session);
        Assert.Equal("First", session!.Title);
        Assert.Equal(2_000, session.UpdatedAt);

        var messages = await _repository.GetMessagesAsync(sessionId);

        var message = Assert.Single(messages);
        Assert.Equal("user", message.Role);
        Assert.Equal("Hi", message.Content);
    }

    [Fact]
    public async Task AnUnknownSessionLoadsNothing()
    {
        Assert.Null(await _repository.GetSessionAsync(404));
        Assert.Empty(await _repository.GetMessagesAsync(404));
    }

    [Fact]
    public async Task MessagesComeBackOldestFirst()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Order", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = sessionId, Role = "user", Content = "later", CreatedAt = 2_000 });
        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = sessionId, Role = "assistant", Content = "earlier", CreatedAt = 1_000 });

        var messages = await _repository.GetMessagesAsync(sessionId);

        Assert.Equal(["later", "earlier"], messages.Select(message => message.Content));
    }

    [Fact]
    public async Task SessionsAreOrderedByActivityNewestFirst()
    {
        await _repository.InsertSessionAsync(
            new ChatSession { Title = "Old", CreatedAt = 0, UpdatedAt = 1_000 });
        await _repository.InsertSessionAsync(
            new ChatSession { Title = "New", CreatedAt = 0, UpdatedAt = 3_000 });
        await _repository.InsertSessionAsync(
            new ChatSession { Title = "Middle", CreatedAt = 0, UpdatedAt = 2_000 });

        var sessions = await _repository.GetSessionsAsync();

        Assert.Equal(["New", "Middle", "Old"], sessions.Select(session => session.Title));
    }

    [Fact]
    public async Task RenamingASessionUpdatesTheTitle()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Old", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.RenameSessionAsync(sessionId, "New");

        var session = await _repository.GetSessionAsync(sessionId);

        Assert.NotNull(session);
        Assert.Equal("New", session!.Title);
    }

    [Fact]
    public async Task TouchingASessionUpdatesItsActivityTime()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Session", CreatedAt = 0, UpdatedAt = 1_000 });

        await _repository.TouchSessionAsync(sessionId, 9_000);

        var session = await _repository.GetSessionAsync(sessionId);

        Assert.NotNull(session);
        Assert.Equal(9_000, session!.UpdatedAt);
    }

    [Fact]
    public async Task DeletingASessionDeletesItsMessages()
    {
        var keepId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Keep", CreatedAt = 0, UpdatedAt = 0 });
        var dropId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Drop", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = keepId, Role = "user", Content = "keep", CreatedAt = 0 });
        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = dropId, Role = "user", Content = "drop", CreatedAt = 0 });

        await _repository.DeleteSessionAsync(dropId);

        var sessions = await _repository.GetSessionsAsync();

        Assert.Equal("Keep", Assert.Single(sessions).Title);
        Assert.Empty(await _repository.GetMessagesAsync(dropId));

        var kept = await _repository.GetMessagesAsync(keepId);

        Assert.Equal("keep", Assert.Single(kept).Content);
    }

    [Fact]
    public async Task WritingRaisesAChangeNotification()
    {
        var raised = 0;
        _repository.Changed += (_, _) => raised++;

        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Session", CreatedAt = 0, UpdatedAt = 0 });
        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = sessionId, Role = "user", Content = "Hi", CreatedAt = 0 });
        await _repository.DeleteSessionAsync(sessionId);

        Assert.Equal(3, raised);
    }

    [Fact]
    public async Task MessagesAreFoundByContentIgnoringCase()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Maths", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage
            {
                SessionId = sessionId,
                Role = "user",
                Content = "How do I integrate x squared?",
                CreatedAt = 0
            });

        var matches = await _repository.FindMessagesAsync("INTEGRATE");

        var match = Assert.Single(matches);
        Assert.Equal(sessionId, match.SessionId);
    }

    [Fact]
    public async Task FindingMessagesIgnoresTheSessionTitle()
    {
        // The title search covers titles, so a title hit must not turn up as a message hit
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Photosynthesis", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage { SessionId = sessionId, Role = "user", Content = "Hello", CreatedAt = 0 });

        Assert.Empty(await _repository.FindMessagesAsync("Photosynthesis"));
    }

    [Fact]
    public async Task MatchingMessagesComeBackNewestFirst()
    {
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Maths", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage
            {
                SessionId = sessionId,
                Role = "user",
                Content = "the derivative of x is 1",
                CreatedAt = 1_000
            });
        await _repository.InsertMessageAsync(
            new ChatMessage
            {
                SessionId = sessionId,
                Role = "assistant",
                Content = "the derivative of x squared is 2x",
                CreatedAt = 2_000
            });

        var matches = await _repository.FindMessagesAsync("derivative");

        Assert.Equal(2, matches.Count);
        Assert.Contains("2x", matches[0].Content);
        Assert.Contains("is 1", matches[1].Content);
    }

    [Fact]
    public async Task APercentSignInTheQueryIsMatchedLiterally()
    {
        // The query reaches SQLite as a plain substring, so its wildcards must not act as one
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Score", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage
            {
                SessionId = sessionId,
                Role = "user",
                Content = "I scored 100% on the paper",
                CreatedAt = 0
            });

        var matches = await _repository.FindMessagesAsync("%");

        Assert.Single(matches);
    }

    [Fact]
    public async Task AnEmptyQueryIsRefused()
    {
        // An empty needle would match every message, which is never what the caller wants
        await Assert.ThrowsAsync<ArgumentException>(() => _repository.FindMessagesAsync(" "));
    }

    [Fact]
    public async Task MessagesAreFoundWhateverTheCaseOfANonAsciiLetter()
    {
        // SQLite's own lower() folds ASCII only, so the context replaces it with the runtime one
        var sessionId = await _repository.InsertSessionAsync(
            new ChatSession { Title = "Deutsch", CreatedAt = 0, UpdatedAt = 0 });

        await _repository.InsertMessageAsync(
            new ChatMessage
            {
                SessionId = sessionId,
                Role = "user",
                Content = "Übung macht den Meister",
                CreatedAt = 0
            });

        Assert.Single(await _repository.FindMessagesAsync("Übung"));
        Assert.Single(await _repository.FindMessagesAsync("übung"));
        Assert.Single(await _repository.FindMessagesAsync("ÜBUNG"));
    }
}
