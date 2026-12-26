window.marked = undefined;
(function () {
  const MD_BASE = 'assets/docs/privacy/privacy.';
  const FALLBACK_LANG = 'en';
  const FALLBACK_ERROR =
    'Failed to load the policy content. Please try again later.';

  let requestSeq = 0;

  function errorText(lang) {
    if (typeof translations === 'object' && translations) {
      const data = translations[lang] || translations[FALLBACK_LANG];
      if (data && data['privacy.loadError']) {
        return data['privacy.loadError'];
      }
    }
    return FALLBACK_ERROR;
  }

  function showError(box, lang) {
    box.innerHTML = '<p class="policy-error">' + errorText(lang) + '</p>';
  }

  // Fetched in a helper so render's catch block can report request failures
  // without a throw that is caught in the same function
  async function loadPolicy(lang) {
    const response = await fetch(MD_BASE + lang + '.md');
    if (!response.ok) throw new Error('HTTP ' + response.status);
    return response.text();
  }

  async function render(lang) {
    if (!lang) return;
    const seq = ++requestSeq;
    const box = document.querySelector('.policy-article');
    if (!box) return;

    // A missing parser is not a request failure, and retrying in the fallback
    // language cannot help, so report it against the requested language
    const marked = window.marked;
    if (!marked || typeof marked.parse !== 'function') {
      console.error(
        'Error loading privacy policy: Markdown parser unavailable',
      );
      showError(box, lang);
      return;
    }

    try {
      const markdown = await loadPolicy(lang);
      // Ignore the response if a newer language request has been issued
      if (seq !== requestSeq) return;
      box.innerHTML = marked.parse(markdown);
    } catch (error) {
      if (seq !== requestSeq) return;
      console.error('Error loading privacy policy:', error);
      if (lang !== FALLBACK_LANG) {
        await render(FALLBACK_LANG);
        return;
      }
      showError(box, lang);
    }
  }

  document.addEventListener('langchange', (event) => {
    render(event.detail && event.detail.lang).catch((error) => {
      // render() handles its own request failures; this guards unexpected errors
      console.error('Error rendering privacy policy:', error);
    });
  });
})();
