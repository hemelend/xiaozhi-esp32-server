# Smart Console Mobile App (`manager-mobile`)

A cross-platform management app built with uni-app v3, Vue 3, and Vite. It supports H5, Android, iOS, and WeChat Mini Programs.

## Platform support

| H5 | iOS | Android | WeChat Mini Program |
| --- | --- | --- | --- |
| Yes | Yes | Yes | Yes |

Component support varies slightly across platforms. Refer to the documentation for the relevant component library.

## Requirements

- Node.js 18 or later
- pnpm 7.30 or later (the repository recommends pnpm 10.x)
- HBuilderX (optional, for native app development and packaging)
- WeChat Developer Tools (optional, for Mini Program development)

## Quick start

1. Copy `env/.env.example` to `env/.env.development`.
2. Set the values for your environment, especially `VITE_SERVER_BASEURL`, `VITE_UNI_APPID`, and `VITE_WX_APPID`.
3. Install dependencies:

   ```bash
   pnpm install
   ```

4. Start the development server for your target:

   - H5: `pnpm dev:h5`
   - WeChat Mini Program: `pnpm dev:mp` or `pnpm dev:mp-weixin`, then import `dist/dev/mp-weixin` in WeChat Developer Tools.
   - Native app: open `manager-mobile` in HBuilderX and run it on a device or emulator.

## Environment variables

Environment files are stored in the repository's `env/` directory and follow Vite's naming convention, such as `.env.development` and `.env.production`.

| Variable | Description |
| --- | --- |
| `VITE_APP_TITLE` | App display name, read by `manifest.config.ts`. |
| `VITE_UNI_APPID` | uni-app AppID used for native app builds. |
| `VITE_WX_APPID` | WeChat Mini Program AppID. |
| `VITE_FALLBACK_LOCALE` | Default locale, for example `zh-Hans`. |
| `VITE_SERVER_BASEURL` | Base HTTP URL of the server. |
| `VITE_DELETE_CONSOLE` | Whether to remove console calls from production builds (`true` or `false`). |
| `VITE_SHOW_SOURCEMAP` | Whether to generate source maps; disabled by default. |
| `VITE_LOGIN_URL` | Route to open when an unauthenticated user needs to sign in. |

Example `env/.env.development`:

```env
VITE_APP_TITLE=Xiaozhi
VITE_FALLBACK_LOCALE=zh-Hans
VITE_UNI_APPID=
VITE_WX_APPID=

VITE_SERVER_BASEURL=http://localhost:8080

VITE_DELETE_CONSOLE=false
VITE_SHOW_SOURCEMAP=false
VITE_LOGIN_URL=/pages/login/index
```

`manifest.config.ts` reads the app title, AppIDs, locale, and related settings from the environment.

## Before running or publishing

1. **Configure app IDs**
   - Create a uni-app application in the [DCloud Developer Center](https://dev.dcloud.net.cn/) and set its AppID in `VITE_UNI_APPID`.
   - Register a Mini Program in the [WeChat Public Platform](https://mp.weixin.qq.com/) and set its AppID in `VITE_WX_APPID`.
2. **Set the server URL**: set `VITE_SERVER_BASEURL` to the address of your server.
3. **Set app branding**: update `VITE_APP_TITLE` and replace `src/static/logo.png` with your app icon.
4. **Review the app configuration** in `manifest.config.ts` and, if needed, update the tab bar in `src/layouts/fg-tabbar/tabbarList.ts`.

## Detailed setup

### Find your uni-app AppID

![Generate AppID](../../docs/images/manager-mobile/Generateappid.png)

Copy the generated AppID to `VITE_UNI_APPID`.

### Run the app locally

![Local run](../../docs/images/manager-mobile/Local Run.png)

#### Debug a native app

1. Open the `manager-mobile` project in HBuilderX.
2. If prompted, re-identify the project.
3. Connect a phone or start an emulator, then run the app.

![Re-identify the project](../../docs/images/manager-mobile/Re-identification items.png)

If HBuilderX does not recognize the project, right-click the project root, choose **Re-identify Project Type**, and select **uni-app**.

## Routing and authentication

- `src/main.ts` registers the `routeInterceptor` plugin.
- Authentication is checked only for routes returned by `getNeedLoginPages` in `@/utils`.
- When a user needs to sign in, the app opens the route configured by `VITE_LOGIN_URL` and preserves the redirect parameters.

## Network requests

- The request client is created with `alova` and `@alova/adapter-uniapp` in `src/http/request/alova.ts`.
- `getEnvBaseUrl` reads the base URL from the environment. `method.config.meta.domain` can select a different domain for a request.
- The client adds the locally stored token (`uni.getStorageSync('token')`) to the `Authorization` header.
- Responses with an HTTP status other than `200` or an application `code` other than `0` are treated as errors. A `401` clears the token and redirects to sign-in.

## Build and publish

### WeChat Mini Program

1. Set `VITE_WX_APPID`.
2. Run `pnpm build:mp`. The build output is in `dist/build/mp-weixin`.
3. Import the output directory in WeChat Developer Tools and upload the Mini Program.
4. Submit the upload for review on the WeChat Public Platform.

### Android and iOS

1. Set `VITE_UNI_APPID`.
2. Run `pnpm build:app`. The build output is in `dist/build/app`.
3. Open the output in HBuilderX.
4. In HBuilderX, choose **Publish > Native App Cloud Packaging**.

During packaging, configure:

1. **App icon and launch screen**: upload the required images.
2. **Version**: set the version number and version name.
3. **Signing certificates**:
   - Android: upload a keystore file.
   - iOS: configure the developer certificate and provisioning profile.
4. **Package identifier**: set the app's Bundle ID.
5. **Build type**: choose a test or release build.
6. Start the cloud packaging process.

For distribution, upload the Android APK to an app store. For iOS, upload the IPA through App Store Connect using an Apple Developer account.

## Project conventions

- Pages and subpackages are generated by `@uni-helper/vite-plugin-uni-pages` from `pages.config.ts`; the tab bar is configured in `src/layouts/fg-tabbar/tabbarList.ts`.
- Components and hooks are auto-imported through `unplugin-auto-import` and `@uni-helper/vite-plugin-uni-components` in `vite.config.ts`.
- Styles use UnoCSS and `src/style/index.scss`.
- State management uses Pinia and `pinia-plugin-persistedstate`.
- ESLint, Husky, and lint-staged provide code checks and formatting before commits.

## Common commands

```bash
# Development
pnpm dev:mp        # Alias for dev:mp-weixin.

# Build
pnpm build:mp       # Alias for build:mp-weixin.

# Other checks
pnpm type-check
pnpm lint
pnpm lint:fix
```

## License

MIT
