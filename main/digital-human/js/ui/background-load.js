// Background Diagram Load Test
(function() {
    const backgroundContainer = document.getElementById('backgroundContainer');

    // Extract background picturesURL
    let bgImageUrl = window.getComputedStyle(backgroundContainer).backgroundImage;
    const urlMatch = bgImageUrl && bgImageUrl.match(/url\(["']?(.*?)["']?\)/);

    if (!urlMatch || !urlMatch[1]) {
        console.warn('No valid background image URL was extracted.');
        return;
    }

    bgImageUrl = urlMatch[1];

    const bgImage = new Image();
    bgImage.onerror = function() {
        console.error('Background image failed to load:', bgImageUrl);
    };

    // Loaded Successful Show Model Loaded
    bgImage.onload = function() {
        modelLoading.style.display = 'flex';
    };

    bgImage.src = bgImageUrl;
})();
