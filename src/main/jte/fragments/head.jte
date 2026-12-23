@param String title
<head>
    <meta charset="UTF-8">
    <meta content="width=device-width, initial-scale=1" name="viewport">
    <title>${title} - SIMPLETON</title>
    <meta content="Predicts which satellites will pass close to each other."
          name="description" property="og:description">
    <meta property="og:title" content="${title} - SIMPLETON">
    <link rel="stylesheet" href="/css/app.css">
    <script>
        // Before paint, so the saved theme doesn't flash
        document.documentElement.classList.toggle('light', localStorage.getItem('theme') === 'light');

        function toggleTheme() {
            const isLight = document.documentElement.classList.toggle('light');
            localStorage.setItem('theme', isLight ? 'light' : 'dark');
            document.dispatchEvent(new Event('themechange'));
        }
    </script>
</head>
