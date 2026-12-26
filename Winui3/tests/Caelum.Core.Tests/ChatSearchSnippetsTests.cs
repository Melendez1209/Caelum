using Caelum.Core.Services;
using Xunit;

namespace Caelum.Core.Tests;

/// <summary>
///     Covers the excerpt the shell search quotes beside a session whose message matched, so a hit
///     deep inside a long turn still reads as a reason to open it.
/// </summary>
public sealed class ChatSearchSnippetsTests
{
    [Fact]
    public void AShortMessageComesBackWhole()
    {
        var snippet = ChatSearchSnippets.Create("Photosynthesis makes oxygen", "oxygen");

        Assert.Equal("Photosynthesis makes oxygen", snippet);
    }

    [Fact]
    public void TheMatchIsCentredInALongMessage()
    {
        var content = new string('a', 100) + "needle" + new string('b', 100);

        var snippet = ChatSearchSnippets.Create(content, "needle", 20);

        Assert.Contains("needle", snippet);
        Assert.StartsWith("…", snippet);
        Assert.EndsWith("…", snippet);
        Assert.Equal(22, snippet.Length);
    }

    [Fact]
    public void LineBreaksAreCollapsed()
    {
        var snippet = ChatSearchSnippets.Create("First line\r\n\r\nsecond line", "second");

        Assert.Equal("First line second line", snippet);
    }

    [Fact]
    public void AQueryLongerThanTheWindowStaysVisible()
    {
        var snippet = ChatSearchSnippets.Create("xx a very long query yy", "a very long query", 8);

        Assert.Contains("a very long query", snippet);
    }

    [Fact]
    public void AMessageWithoutTheQueryIsCutFromTheStart()
    {
        // Defensive: the caller only asks for messages that matched
        Assert.Equal("abc…", ChatSearchSnippets.Create("abcdef", "zzz", 3));
    }

    [Fact]
    public void ABlankMessageGivesNothing()
    {
        Assert.Equal(string.Empty, ChatSearchSnippets.Create(" \r\n ", "anything"));

        Assert.Equal(string.Empty, ChatSearchSnippets.Create("text", "text", 0));
    }
}