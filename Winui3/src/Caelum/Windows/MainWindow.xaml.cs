using System.Globalization;
using Caelum.Core.Data;
using Caelum.Core.Domain;
using Caelum.Core.Localization;
using Caelum.Core.Services;
using Caelum.Pages;
using Caelum.Services;
using Microsoft.UI.Windowing;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Navigation;

namespace Caelum.Windows;

/// <summary>
///     The application shell.
/// </summary>
/// <remarks>
///     A <see cref="TitleBar" /> sits above a <see cref="NavigationView" />, which is the arrangement the
///     Windows App SDK recommends: the TitleBar owns the drag region, the caption buttons and the
///     back button, while the NavigationView drives a single <see cref="Frame" /> for all pages.
///     This matches the WinUI Notes sample and the Fluent Design navigation guidance.
/// </remarks>
public sealed partial class MainWindow
{
    private readonly StringLocalizer _strings = new();
    private readonly ThemeService _themeService;

    /// <summary>The last session list rendered into the pane, so unchanged writes do not rebuild it.</summary>
    private string? _builtSignature;

    /// <summary>Set while the selection is changed from code, to keep the handler from re-entering.</summary>
    private bool _suppressSelection;

    /// <summary>
    ///     How long the shell waits after a keystroke before asking the database, so a fast typist
    ///     does not queue one query per character.
    /// </summary>
    private const int SearchDebounceMilliseconds = 120;

    /// <summary>How many rows the suggestion list shows at most.</summary>
    private const int SuggestionLimit = 8;

    /// <summary>Cancels the message lookup in flight when a newer keystroke supersedes it.</summary>
    private CancellationTokenSource? _searchCancellation;

    /// <summary>Creates the window, wires the shell up and opens the landing page.</summary>
    public MainWindow()
    {
        InitializeComponent();

        // Defensive: the shell is only opened after AppServices.InitialiseAsync() has completed,
        // but guard against a null theme service in case initialisation order ever changes.
        _themeService = AppServices.Theme ?? throw new InvalidOperationException(
            $"{nameof(AppServices)}.{nameof(AppServices.Theme)} has not been initialised yet.");

        _themeService.ThemeChanged += OnThemeChanged;

        AppTitleBar.Title = _strings.Get("app_name");
        TitleSearchBox.PlaceholderText = _strings.Get("search_hint");

        // Both of these only take effect from code. Setting ExtendsContentIntoTitleBar from XAML is
        // an error, and doing it late would flash the system title bar before replacing it
        ExtendsContentIntoTitleBar = true;
        SetTitleBar(AppTitleBar);

        // The bar carries interactive content (the search box), for which the Fluent guidance is a
        // taller title bar. The system caption buttons are rendered at the standard height otherwise,
        // so they would fill only the top of the bar and their touch target would not match it.
        // PreferredHeightOption requires ExtendsContentIntoTitleBar to be set first
        if (AppWindowTitleBar.IsCustomizationSupported())
            AppWindow.TitleBar.PreferredHeightOption = TitleBarHeightOption.Tall;

        DesktopShare.Initialise(this);

        ApplyCaptions();

        // The session list under the assistant tab follows the stored conversations
        AppServices.Chats.Reloaded += OnChatsReloaded;
        BuildSessions();

        // Start on the dashboard. The navigation item below is selected to match.
        MainFrame.Navigate(typeof(HomePage));

        if (Navigation.MenuItems.FirstOrDefault() is NavigationViewItem firstItem) Navigation.SelectedItem = firstItem;

        // Keep the NavigationView selection in step with the frame, including when the student
        // taps the back button and the frame unwinds to a previous page.
        MainFrame.Navigated += OnMainFrameNavigated;

        // The first navigation happened before the handler above was attached, so the title bar's
        // back button needs its initial state set by hand.
        ApplyBackButton();

        Closed += OnClosed;
        Activated += OnWindowActivated;
        ApplyTheme();
    }

    /// <summary>
    ///     Coming back to the window is the moment the system theme can have changed underneath a
    ///     "follow system" preference, since nothing raised a notification while the window was idle.
    /// </summary>
    private void OnWindowActivated(object sender, WindowActivatedEventArgs args)
    {
        if (args.WindowActivationState == WindowActivationState.Deactivated) return;

        _themeService.Refresh();
    }

    private void ApplyCaptions()
    {
        HomeItem.Content = _strings.Get("home");
        HistoryItem.Content = _strings.Get("history");
        ProphetsItem.Content = _strings.Get("prophets");
        NewSessionItem.Content = _strings.Get("chat_new_session");
        // The pane's settings item is built by NavigationView itself and comes with the framework's
        // own caption, which would keep answering in the shell language after the student switches.
        // SettingsItem is typed object here, as opposed to the NavigationViewItem it really is
        if (Navigation.SettingsItem is NavigationViewItem settingsItem)
            settingsItem.Content = _strings.Get("settings");
    }

    // ------------------------------------------------------------------
    // Assistant sessions
    // ------------------------------------------------------------------

    private void OnChatsReloaded(object? sender, EventArgs e)
    {
        BuildSessions();
    }

    /// <summary>
    ///     Rebuilds the session entries under the assistant tab. The new-chat entry stays at the top,
    ///     and the sessions are inserted below it in the order the service reports (most recent first).
    /// </summary>
    private void BuildSessions()
    {
        var sessions = AppServices.Chats.Sessions;

        // The service raises Reloaded for every write, but the pane only shows ids and titles, so a
        // rebuild is skipped until one of those actually changes
        var signature = string.Join(
            "|",
            sessions.Select(session => $"{session.Id}:{session.Title}"));

        if (signature == _builtSignature) return;

        _builtSignature = signature;

        // Drop the previous session entries, keeping the new-chat entry that sits at the top
        while (ProphetsItem.MenuItems.Count > 1)
            ProphetsItem.MenuItems.RemoveAt(1);

        for (var index = sessions.Count - 1; index >= 0; index--)
        {
            var session = sessions[index];

            var item = new NavigationViewItem
            {
                Content = string.IsNullOrWhiteSpace(session.Title)
                    ? _strings.Get("chat_title_default")
                    : session.Title,
                Tag = $"Session:{session.Id}",
                Icon = new SymbolIcon(Symbol.Message)
            };

            var rename = new MenuFlyoutItem
            {
                Text = _strings.Get("chat_rename_session"),
                Tag = session.Id
            };

            rename.Click += OnRenameSessionClick;

            var delete = new MenuFlyoutItem
            {
                Text = _strings.Get("chat_delete_session"),
                Tag = session.Id
            };

            delete.Click += OnDeleteSessionClick;

            var flyout = new MenuFlyout();
            flyout.Items.Add(rename);
            flyout.Items.Add(delete);

            item.ContextFlyout = flyout;

            ProphetsItem.MenuItems.Insert(1, item);
        }

        RestoreSessionSelection();
    }

    /// <summary>
    ///     Puts the pane selection back on the entry for the current session after the entries have
    ///     been rebuilt, because removing the selected item clears the highlight.
    /// </summary>
    private void RestoreSessionSelection()
    {
        var current = AppServices.Chats.CurrentSession;

        if (current is null) return;

        foreach (var item in ProphetsItem.MenuItems)
        {
            if (item is NavigationViewItem child &&
                string.Equals(child.Tag as string, $"Session:{current.Id}", StringComparison.Ordinal))
            {
                SetSelectedItem(child);
                return;
            }
        }
    }

    private void SetSelectedItem(NavigationViewItem item)
    {
        if (ReferenceEquals(Navigation.SelectedItem, item)) return;

        _suppressSelection = true;

        Navigation.SelectedItem = item;

        _suppressSelection = false;
    }

    private async Task NewSessionAsync()
    {
        await AppServices.Chats.CreateAsync().ConfigureAwait(true);

        MainFrame.Navigate(typeof(ProphetsPage));
    }

    private async Task SwitchSessionAsync(long sessionId)
    {
        await AppServices.Chats.SwitchAsync(sessionId).ConfigureAwait(true);

        if (MainFrame.Content is ProphetsPage page)
            await page.ReloadAsync().ConfigureAwait(true);
        else
            MainFrame.Navigate(typeof(ProphetsPage));
    }

    private async void OnDeleteSessionClick(object sender, RoutedEventArgs e)
    {
        if (sender is not MenuFlyoutItem item || item.Tag is not long sessionId) return;

        var dialog = new ContentDialog
        {
            Title = _strings.Get("attention"),
            Content = _strings.Get("chat_delete_confirm"),
            PrimaryButtonText = _strings.Get("delete"),
            CloseButtonText = _strings.Get("cancel"),
            XamlRoot = MainFrame.XamlRoot
        };

        if (await dialog.ShowAsync() != ContentDialogResult.Primary) return;

        await AppServices.Chats.DeleteAsync(sessionId).ConfigureAwait(true);

        BuildSessions();

        if (MainFrame.Content is ProphetsPage page)
            await page.ReloadAsync().ConfigureAwait(true);
    }

    /// <summary>
    ///     Opens the rename dialog. The auto button asks the model to summarise the conversation and
    ///     fills the box with the result, so the student can still edit it before saving.
    /// </summary>
    private async void OnRenameSessionClick(object sender, RoutedEventArgs e)
    {
        if (sender is not MenuFlyoutItem item || item.Tag is not long sessionId) return;

        var session = AppServices.Chats.Sessions.FirstOrDefault(candidate => candidate.Id == sessionId);

        var currentTitle = session is null || string.IsNullOrWhiteSpace(session.Title)
            ? _strings.Get("chat_title_default")
            : session.Title;

        var input = new TextBox
        {
            Text = currentTitle,
            MinWidth = 300,
            PlaceholderText = _strings.Get("chat_title_default"),
            HorizontalAlignment = HorizontalAlignment.Stretch
        };

        var autoButton = new Button
        {
            Content = _strings.Get("chat_rename_auto"),
            VerticalAlignment = VerticalAlignment.Center
        };

        var progress = new ProgressRing
        {
            Width = 20,
            Height = 20,
            IsActive = false,
            Visibility = Visibility.Collapsed
        };

        var status = new TextBlock
        {
            MaxLines = 2,
            TextTrimming = TextTrimming.CharacterEllipsis,
            TextWrapping = TextWrapping.Wrap,
            Visibility = Visibility.Collapsed
        };

        // The caption style is a framework resource, so it is looked up rather than assumed
        if (Application.Current.Resources.TryGetValue("CaptionTextBlockStyle", out var caption))
            status.Style = caption as Style;

        var row = new Grid { ColumnSpacing = 8 };
        row.ColumnDefinitions.Add(new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) });
        row.ColumnDefinitions.Add(new ColumnDefinition());
        row.ColumnDefinitions.Add(new ColumnDefinition());

        Grid.SetColumn(input, 0);
        Grid.SetColumn(progress, 1);
        Grid.SetColumn(autoButton, 2);

        row.Children.Add(input);
        row.Children.Add(progress);
        row.Children.Add(autoButton);

        var content = new StackPanel { Spacing = 8 };
        content.Children.Add(row);
        content.Children.Add(status);

        void ShowStatus(string message)
        {
            status.Text = message;
            status.Visibility = Visibility.Visible;
        }

        async void OnAutoTitle(object source, RoutedEventArgs args)
        {
            if (!AppServices.Llm.IsConfigured)
            {
                ShowStatus(_strings.Get("llm_not_configured"));
                return;
            }

            autoButton.IsEnabled = false;
            progress.IsActive = true;
            progress.Visibility = Visibility.Visible;
            status.Visibility = Visibility.Collapsed;

            try
            {
                // A reasoning model can take a while to get round to a short title
                using var cancellation = new CancellationTokenSource(TimeSpan.FromSeconds(90));

                var messages = await AppServices.Chats.GetMessagesAsync(sessionId).ConfigureAwait(true);

                if (messages.Count == 0)
                {
                    ShowStatus(_strings.Get("chat_rename_no_messages"));
                    return;
                }

                var result = await AppServices.Llm
                    .GenerateTitleAsync(messages, cancellation.Token)
                    .ConfigureAwait(true);

                // Naming the chat from its opening message is a good enough answer when the
                // conversation itself cannot be summarised
                if (!result.IsSuccess &&
                    messages.FirstOrDefault(message => message.Role == "user") is { } first)
                {
                    result = await AppServices.Llm
                        .GenerateTitleAsync(first.Content, cancellation.Token)
                        .ConfigureAwait(true);
                }

                if (!result.IsSuccess || string.IsNullOrWhiteSpace(result.Content))
                {
                    CrashLog.Log(new InvalidOperationException(
                        $"Automatic title failed: {result.ErrorKind}. {result.Detail}"));

                    ShowStatus(LocalizeLlmError(result.ErrorKind));
                    return;
                }

                input.Text = result.Content;
            }
            catch (Exception exception)
            {
                CrashLog.Log(exception);
                ShowStatus(_strings.Get("llm_error_generic"));
            }
            finally
            {
                autoButton.IsEnabled = true;
                progress.IsActive = false;
                progress.Visibility = Visibility.Collapsed;
            }
        }

        autoButton.Click += OnAutoTitle;

        var dialog = new ContentDialog
        {
            Title = _strings.Get("chat_rename_session"),
            Content = content,
            PrimaryButtonText = _strings.Get("chat_rename_confirm"),
            CloseButtonText = _strings.Get("cancel"),
            XamlRoot = MainFrame.XamlRoot
        };

        if (await dialog.ShowAsync() != ContentDialogResult.Primary) return;

        // An empty name falls back to the default title the pane shows
        await AppServices.Chats.RenameAsync(sessionId, input.Text.Trim()).ConfigureAwait(true);
    }

    /// <summary>Turns a model failure into the caption the rename dialog shows.</summary>
    private string LocalizeLlmError(LlmErrorKind kind) => kind switch
    {
        LlmErrorKind.NotConfigured => _strings.Get("llm_not_configured"),
        LlmErrorKind.Unauthorized => _strings.Get("llm_error_unauthorized"),
        LlmErrorKind.NotFound => _strings.Get("llm_error_not_found"),
        LlmErrorKind.RateLimited => _strings.Get("llm_error_rate_limited"),
        LlmErrorKind.Network => _strings.Get("llm_error_network"),
        LlmErrorKind.Cancelled => _strings.Get("llm_error_cancelled"),
        _ => _strings.Get("llm_error_generic")
    };

    /// <summary>
    ///     Picks the navigation entry that represents the conversation the chat page is showing, so
    ///     the pane highlights the current session rather than only the assistant tab.
    /// </summary>
    private NavigationViewItem ResolveProphetsItem()
    {
        var currentId = AppServices.Chats.CurrentSession?.Id;

        if (currentId is not null)
        {
            foreach (var item in ProphetsItem.MenuItems)
            {
                if (item is NavigationViewItem child &&
                    string.Equals(child.Tag as string, $"Session:{currentId.Value}", StringComparison.Ordinal))
                    return child;
            }
        }

        return ProphetsItem;
    }

    /// <summary>
    ///     Stores the search query typed into the title bar and refreshes the suggestion list. The
    ///     history page listens for the change, so the box can live in the shell and still drive the
    ///     list.
    /// </summary>
    private async void OnTitleSearchChanged(
        AutoSuggestBox sender,
        AutoSuggestBoxTextChangedEventArgs args)
    {
        // The box is also written from code when a row is opened; only a keystroke asks for a lookup
        if (args.Reason != AutoSuggestionBoxTextChangeReason.UserInput) return;

        AppServices.Search.SetQuery(sender.Text);

        await UpdateSearchSuggestionsAsync(sender).ConfigureAwait(true);
    }

    /// <summary>
    ///     Fills the suggestion list. The exams and session titles come from memory and appear at
    ///     once; the messages are then searched in the database and appended, so the list grows as
    ///     the student types rather than waiting for the slower half. A blank query offers nothing,
    ///     so the list stays shut until the student types.
    /// </summary>
    /// <remarks>
    ///     A newer keystroke cancels the lookup in flight, and its own check discards the result, so
    ///     a slow query can never overwrite the list a later one has already filled.
    /// </remarks>
    private async Task UpdateSearchSuggestionsAsync(AutoSuggestBox sender)
    {
        // Cancel the lookup in flight. Its own finally block disposes the source it owns, so the
        // cancellation never lands on a source a running query still registers with.
        _searchCancellation?.Cancel();

        using var cancellation = new CancellationTokenSource();

        _searchCancellation = cancellation;

        try
        {
            var query = sender.Text.Trim();

            if (query.Length == 0)
            {
                sender.ItemsSource = null;

                return;
            }

            var entries = CollectTitleEntries(query);

            ShowSuggestions(sender, entries, query);

            await Task.Delay(SearchDebounceMilliseconds, cancellation.Token).ConfigureAwait(true);

            var hits = await AppServices.Chats.SearchMessagesAsync(query, cancellation.Token)
                .ConfigureAwait(true);

            if (cancellation.IsCancellationRequested) return;

            // The box may have moved on while the query ran
            if (!string.Equals(sender.Text.Trim(), query, StringComparison.Ordinal)) return;

            // A session whose title matched already has a row; its message only adds a second one
            var titled = entries
                .Where(entry => entry.IsSession)
                .Select(entry => entry.Id)
                .ToHashSet();

            entries.AddRange(
                hits.Where(hit => !titled.Contains(hit.Session.Id))
                    .Select(hit => new SearchEntry(
                        SessionTitle(hit.Session),
                        QuoteMessage(hit.Message.Content, query),
                        hit.Session.Id,
                        IsSession: true,
                        MessageId: hit.Message.Id)));

            ShowSuggestions(sender, entries, query);
        }
        catch (OperationCanceledException)
        {
            // A newer keystroke took over; its own lookup is filling the list
        }
        finally
        {
            if (ReferenceEquals(_searchCancellation, cancellation)) _searchCancellation = null;
        }
    }

    /// <summary>
    ///     The exams and assistant sessions whose title holds the query, straight from memory. The
    ///     message search is left to the caller because it has to cross into the database.
    /// </summary>
    private List<SearchEntry> CollectTitleEntries(string query)
    {
        var entries = new List<SearchEntry>();

        entries.AddRange(
            AppServices.Exams.Exams
                .Where(exam => exam.Exam.Name.Contains(
                    query,
                    StringComparison.CurrentCultureIgnoreCase))
                .Select(exam => new SearchEntry(
                    exam.Exam.Name,
                    ExamDates.FormatDateRange(exam.Exam.StartDate, exam.Exam.EndDate),
                    exam.Exam.Id,
                    IsSession: false)));

        entries.AddRange(
            AppServices.Chats.Sessions
                .Where(session => SessionTitle(session)
                    .Contains(query, StringComparison.CurrentCultureIgnoreCase))
                .Select(session => new SearchEntry(
                    SessionTitle(session),
                    $"{_strings.Get("search_session")} · {FormatSessionTime(session.UpdatedAt)}",
                    session.Id,
                    IsSession: true)));

        return entries;
    }

    /// <summary>Publishes the rows the student sees, the ones starting with the query first.</summary>
    private static void ShowSuggestions(
        AutoSuggestBox sender,
        IEnumerable<SearchEntry> entries,
        string query)
    {
        sender.ItemsSource = entries
            .OrderByDescending(entry => entry.Title.StartsWith(
                query,
                StringComparison.CurrentCultureIgnoreCase))
            .ThenBy(entry => entry.Title, StringComparer.CurrentCultureIgnoreCase)
            .Take(SuggestionLimit)
            .ToList();
    }

    /// <summary>The session caption followed by a quote of the message that matched.</summary>
    private string QuoteMessage(string content, string query) =>
        $"{_strings.Get("search_session")} · \"{ChatSearchSnippets.Create(content, query)}\"";

    private void OnSearchSuggestionChosen(AutoSuggestBox sender, AutoSuggestBoxSuggestionChosenEventArgs args)
    {
        if (args.SelectedItem is not SearchEntry entry) return;

        OpenEntry(entry);
    }

    private void OnSearchQuerySubmitted(AutoSuggestBox sender, AutoSuggestBoxQuerySubmittedEventArgs args)
    {
        // Enter opens the row the student actually highlighted in the list; a plain Enter on
        // typed text leaves the history filter alone
        if (args.ChosenSuggestion is not SearchEntry entry) return;

        OpenEntry(entry);
    }

    /// <summary>
    ///     Opens the chosen row and leaves the box showing its title, so the query and the page
    ///     behind it agree.
    /// </summary>
    private void OpenEntry(SearchEntry entry)
    {
        AppServices.Search.SetQuery(entry.Title);
        TitleSearchBox.Text = entry.Title;

        if (entry.IsSession)
        {
            OpenSession(entry.Id, entry.MessageId);
            return;
        }

        MainFrame.Navigate(typeof(DetailPage), entry.Id);
    }

    /// <summary>
    ///     Opens a session, scrolling to one of its messages when the row came from a message hit.
    ///     A title hit leaves the message at zero, so the transcript opens at its newest turn.
    /// </summary>
    private async void OpenSession(long sessionId, long messageId)
    {
        await AppServices.Chats.SwitchAsync(sessionId).ConfigureAwait(true);

        if (MainFrame.Content is ProphetsPage page)
            await page.ReloadAsync(messageId).ConfigureAwait(true);
        else
            MainFrame.Navigate(
                typeof(ProphetsPage),
                new ChatMessageTarget(messageId));
    }

    private string SessionTitle(ChatSession session) =>
        string.IsNullOrWhiteSpace(session.Title) ? _strings.Get("chat_title_default") : session.Title;

    private string FormatSessionTime(long updatedAt)
    {
        if (updatedAt <= 0) return string.Empty;

        return DateTimeOffset.FromUnixTimeMilliseconds(updatedAt)
            .LocalDateTime
            .ToString("yyyy-MM-dd HH:mm", CultureInfo.CurrentCulture);
    }

    private void OnThemeChanged(object? sender, EventArgs e)
    {
        ApplyTheme();
    }

    private void ApplyTheme()
    {
        if (Content is not FrameworkElement root) return;

        root.RequestedTheme = _themeService.ShouldUseAppTheme
            ? ElementTheme.Dark
            : ElementTheme.Light;
    }

    /// <summary>The pane toggle lives in the title bar, so the handler lives here too.</summary>
    private void OnPaneToggleRequested(TitleBar sender, object args)
    {
        Navigation.IsPaneOpen = !Navigation.IsPaneOpen;
    }

    /// <summary>
    ///     Handles the back button in the TitleBar. Unwinds the main frame; when there is nowhere
    ///     left to go the window closes, which is what the system back gesture does on an app that
    ///     has nowhere left to go.
    /// </summary>
    private void OnBackRequested(TitleBar sender, object args)
    {
        if (MainFrame.CanGoBack)
            MainFrame.GoBack();
        else
            Close();
    }

    /// <summary>
    ///     The pane toggle has no meaning once the NavigationView flattens its items into a horizontal
    ///     strip at the top, which it does on a narrow window.
    /// </summary>
    private void OnDisplayModeChanged(NavigationView sender, NavigationViewDisplayModeChangedEventArgs args)
    {
        AppTitleBar.IsPaneToggleButtonVisible =
            Navigation.PaneDisplayMode != NavigationViewPaneDisplayMode.Top;
    }

    /// <summary>
    ///     Routes a pane selection. Every tag is matched explicitly: a catch-all would quietly send
    ///     a misspelt or newly added item to the dashboard instead of showing that it is unhandled.
    /// </summary>
    private async void OnTabSelectionChanged(
        NavigationView sender,
        NavigationViewSelectionChangedEventArgs args)
    {
        if (_suppressSelection) return;

        // NavigationView contributes a settings item of its own, below the footer items and shown
        // without being asked for, because IsSettingsVisible is true by default. The control builds
        // it, so it belongs to neither collection and carries no Tag, which leaves the switch below
        // unable to see it. IsSettingsSelected is the flag raised for exactly that item, and the one
        // the WinUI Gallery sample tests; it is asked before the cast because the settings item is
        // not one of ours. Without it the pane offers a settings button that does nothing at all.
        if (args.IsSettingsSelected)
        {
            MainFrame.Navigate(typeof(SettingsPage));
            return;
        }

        if (args.SelectedItem is not NavigationViewItem item) return;

        switch (item.Tag as string)
        {
            case "History":
                MainFrame.Navigate(typeof(HistoryPage));
                break;

            case "Home":
                MainFrame.Navigate(typeof(HomePage));
                break;

            case "Prophets":
                MainFrame.Navigate(typeof(ProphetsPage));
                break;

            case "NewSession":
                await NewSessionAsync().ConfigureAwait(true);
                break;

            default:
                // A session entry carries its id in the tag; anything else is left alone so a
                // misspelt tag cannot quietly navigate to the dashboard
                if (item.Tag is string tag &&
                    tag.StartsWith("Session:", StringComparison.Ordinal) &&
                    long.TryParse(
                        tag["Session:".Length..],
                        NumberStyles.Integer,
                        CultureInfo.InvariantCulture,
                        out var sessionId))
                {
                    // The pane sets the selection back to the current session after a rebuild, which
                    // raises this event again; that is not a request to switch
                    if (AppServices.Chats.CurrentSession?.Id == sessionId) return;

                    await SwitchSessionAsync(sessionId).ConfigureAwait(true);
                }

                break;
        }
    }

    /// <summary>
    ///     Keeps the NavigationView selection in step with the frame, including when the student
    ///     taps the back button and the frame unwinds to a previous page. Child pages such as
    ///     DetailPage or InputtingPage keep the current selection because they belong to the tab
    ///     that opened them.
    /// </summary>
    private void OnMainFrameNavigated(object sender, NavigationEventArgs e)
    {
        var page = MainFrame.Content;

        var selected = page switch
        {
            HomePage => HomeItem,
            HistoryPage => HistoryItem,
            ProphetsPage => ResolveProphetsItem(),
            SettingsPage when Navigation.SettingsItem is NavigationViewItem settingsItem => settingsItem,
            _ => Navigation.SelectedItem as NavigationViewItem
        };

        if (selected is not null)
            SetSelectedItem(selected);

        ApplyBackButton();
    }

    /// <summary>
    ///     Keeps the title bar's back button in step with the frame. Called on every navigation,
    ///     because <see cref="Frame.CanGoBack" /> raises no change notification a binding could use.
    /// </summary>
    private void ApplyBackButton()
    {
        AppTitleBar.IsBackButtonVisible = MainFrame.CanGoBack;
    }

    private void OnClosed(object sender, WindowEventArgs args)
    {
        _themeService.ThemeChanged -= OnThemeChanged;
        AppServices.Chats.Reloaded -= OnChatsReloaded;

        AppServices.Shutdown();
    }
}
