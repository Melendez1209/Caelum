using Microsoft.EntityFrameworkCore;

namespace Caelum.Core.Data;

/// <summary>Access to the single settings row that drives theme, language and onboarding state.</summary>
public interface ISettingsRepository
{
    /// <summary>Raised after the stored row changes, so the shell can re-apply the theme.</summary>
    event EventHandler? Changed;

    /// <summary>
    ///     Creates the row with defaults when it is missing and returns whatever is stored afterwards,
    ///     so callers always receive a usable instance.
    /// </summary>
    Task<Settings> InitialiseAsync(CancellationToken cancellationToken = default);

    /// <summary>The stored row, or <see langword="null" /> before <see cref="InitialiseAsync" /> has run.</summary>
    Task<Settings?> GetAsync(CancellationToken cancellationToken = default);

    /// <summary>Writes every field of <paramref name="settings" /> back, inserting the row if needed.</summary>
    Task SaveAsync(Settings settings, CancellationToken cancellationToken = default);
}

/// <summary>
///     The settings row. Every operation runs through the context's gate, because the repositories
///     share one <see cref="CaelumDbContext" />.
/// </summary>
/// <inheritdoc />
public sealed class SettingsRepository(CaelumDbContext context) : ISettingsRepository
{
    /// <summary>The primary key of the one and only settings row.</summary>
    public const int SingletonId = 1;

    /// <inheritdoc />
    public event EventHandler? Changed;

    /// <inheritdoc />
    public async Task<Settings> InitialiseAsync(CancellationToken cancellationToken = default)
    {
        return await context.Gate.RunAsync(
            async () =>
            {
                var stored = await ReadAsync(cancellationToken).ConfigureAwait(false);

                if (stored is not null) return stored;

                var defaults = new Settings { Id = SingletonId };

                context.Settings.Add(defaults);
                await context.SaveChangesAsync(cancellationToken).ConfigureAwait(false);

                RaiseChanged();

                return defaults;
            },
            cancellationToken).ConfigureAwait(false);
    }

    /// <inheritdoc />
    public Task<Settings?> GetAsync(CancellationToken cancellationToken = default)
    {
        return context.Gate.RunAsync(
            () => ReadAsync(cancellationToken),
            cancellationToken);
    }

    /// <inheritdoc />
    public Task SaveAsync(Settings settings, CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(settings);

        return context.Gate.RunAsync(
            async () =>
            {
                var stored = await context.Settings
                    .FirstOrDefaultAsync(candidate => candidate.Id == settings.Id, cancellationToken)
                    .ConfigureAwait(false);

                if (stored is null)
                {
                    settings.Id = SingletonId;
                    context.Settings.Add(settings);
                }
                else
                {
                    stored.AppThemeValue = settings.AppThemeValue;
                    stored.IsHighContrastMode = settings.IsHighContrastMode;
                    stored.SelectedLanguage = settings.SelectedLanguage;
                    stored.IsFirstLogin = settings.IsFirstLogin;
                    stored.Identity = settings.Identity;
                    stored.Grade = settings.Grade;
                    stored.Region = settings.Region;
                    stored.SelectedSubjects = settings.SelectedSubjects;
                    stored.TrendMetric = settings.TrendMetric;
                    stored.SubjectMetric = settings.SubjectMetric;
                    stored.HistoryViewMode = settings.HistoryViewMode;
                    stored.LlmProviderValue = settings.LlmProviderValue;
                    stored.LlmBaseUrl = settings.LlmBaseUrl;
                    stored.LlmModel = settings.LlmModel;
                    stored.CurrentChatSessionId = settings.CurrentChatSessionId;
                }

                await context.SaveChangesAsync(cancellationToken).ConfigureAwait(false);

                RaiseChanged();
            },
            cancellationToken);
    }

    /// <summary>The stored row, for a caller already holding the gate.</summary>
    private Task<Settings?> ReadAsync(CancellationToken cancellationToken)
    {
        return context.Settings
            .AsNoTracking()
            .FirstOrDefaultAsync(settings => settings.Id == SingletonId, cancellationToken);
    }

    private void RaiseChanged()
    {
        Changed?.Invoke(this, EventArgs.Empty);
    }
}