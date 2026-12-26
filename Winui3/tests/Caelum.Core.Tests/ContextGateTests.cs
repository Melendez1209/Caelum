using Caelum.Core.Data;
using Xunit;

namespace Caelum.Core.Tests;

/// <summary>
///     Covers the gate every repository runs its context work through, so the single shared context
///     never sees two operations at once.
/// </summary>
public sealed class ContextGateTests
{
    [Fact]
    public async Task TheGateRunsOneOperationAtATime()
    {
        var gate = new ContextGate();

        var inFlight = 0;
        var peak = 0;

        async Task<int> Operation()
        {
            var current = Interlocked.Increment(ref inFlight);

            peak = Math.Max(peak, current);

            await Task.Delay(20);

            Interlocked.Decrement(ref inFlight);

            return current;
        }

        var operations = Enumerable.Range(0, 8).Select(_ => gate.RunAsync(Operation)).ToArray();

        await Task.WhenAll(operations);

        Assert.Equal(1, peak);
    }

    [Fact]
    public async Task TheGateHandsBackTheResult()
    {
        var gate = new ContextGate();

        var result = await gate.RunAsync(() => Task.FromResult("value"));

        Assert.Equal("value", result);
    }

    [Fact]
    public async Task TheGateReleasesTheSlotWhenAnOperationFails()
    {
        var gate = new ContextGate();

        await Assert.ThrowsAsync<InvalidOperationException>(() => gate.RunAsync<int>(async () =>
        {
            await Task.Yield();
            throw new InvalidOperationException("boom");
        }));

        // A slot left held would block every later operation, so the next one must still run
        Assert.Equal(1, await gate.RunAsync(() => Task.FromResult(1)));
    }
}