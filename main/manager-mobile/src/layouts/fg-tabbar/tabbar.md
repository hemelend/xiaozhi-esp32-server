# Tab Bar Modes

The tab bar can be implemented in four ways:

- **0. No tab bar** — The app has a single page entry and displays no bottom tab bar. This is suitable for temporary or single-purpose pages.
- **1. Native tab bar** — Use `switchTab` to navigate between cached tab pages.
  - **Advantages:** Native rendering and page caching.
  - **Limitations:** Selection states are usually represented by two icon images. To change icon colors, provide different images or use an icon font.
- **2. Cached custom tab bar** — Use `switchTab` to navigate between cached pages. A third-party UI library provides the tab bar, while the native tab bar is hidden.
  - **Advantages:** Flexible styling, SVG icons, configurable text colors, and page caching.
  - **Limitation:** The tab bar may briefly flash on the first tap.
- **3. Uncached custom tab bar** — Use `navigateTo` to navigate between pages, so pages are not cached. A third-party UI library provides the tab bar.
  - **Advantages:** Flexible styling, SVG icons, and configurable text colors.
  - **Limitations:** Pages are not cached, and the tab bar may briefly flash on the first tap.

> The sample illustrates tab bar styling and behavior. Confirm that the selected template supports the mode you need.
