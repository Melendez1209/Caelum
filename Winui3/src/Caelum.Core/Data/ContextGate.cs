namespace Caelum.Core.Data;

/// <summary>
///     Serialises the operations that share one <see cref="CaelumDbContext" />. EF Core allows a
///     context to run one operation at a time, and the repositories all sit on the same context, so a
///     query started while another is still under way would otherwise throw.
/// </summary>
/// <remarks>
///     The gate completes synchronously while nothing is waiting, which is the case today because
///     Microsoft.Data.Sqlite runs its operations synchronously. It is here so the guarantee does not
///     depend on that: a provider that becomes truly asynchronous, or a caller on another thread,
///     would otherwise turn a race into a crash.
/// </remarks>
public sealed class ContextGate
{
    /// <summary>The single slot: one operation at a time.</summary>
    private readonly SemaphoreSlim _slot = new(1, 1);

    /// <summary>
    ///     Runs one context operation, waiting for whatever is already under way. The change
    ///     notification a write raises is inside the operation, so the reload it triggers waits here
    ///     and runs once the write has released the slot.
    /// </summary>
    public async Task<T> RunAsync<T>(
        Func<Task<T>> operation,
        CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(operation);

        await _slot.WaitAsync(cancellationToken).ConfigureAwait(false);

        try
        {
            return await operation().ConfigureAwait(false);
        }
        finally
        {
            _slot.Release();
        }
    }

    /// <summary>Runs one context operation that reports no result.</summary>
    public async Task RunAsync(Func<Task> operation, CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(operation);

        await _slot.WaitAsync(cancellationToken).ConfigureAwait(false);

        try
        {
            await operation().ConfigureAwait(false);
        }
        finally
        {
            _slot.Release();
        }
    }
}