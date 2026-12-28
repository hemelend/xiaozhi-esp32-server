import smCrypto from 'sm-crypto'
import { pages, subPackages } from '@/pages.json'

import { isMpWeixin } from './platform'
import { ensureSecureRandomReady } from './secure-random'

/**
 * 获取 sm2 模块（确保密码学安全随机源已就绪）。
 *
 * sm-crypto >= 0.5.0（CVE-2026-73567 修复）强制要求 crypto.getRandomValues。
 * 小程序等环境没有该 API，项目中通过 pnpm patch（patches/sm-crypto@0.5.8.patch）
 * 将 sm-crypto 的熵池初始化推迟到首次取随机字节时，并由 secure-random.ts 提供
 * 垫片。因此小程序端首次调用 sm2 前必须 await 本方法，用 wx.getRandomValues
 * 预热真随机缓冲池；浏览器 / Node 等原生支持 globalThis.crypto 的环境立即就绪。
 */
async function getSm2(): Promise<typeof smCrypto.sm2> {
  await ensureSecureRandomReady()
  return smCrypto.sm2
}

/**
 * Storage key for the runtime server URL override.
 */
export const SERVER_BASE_URL_OVERRIDE_KEY = 'server_base_url_override'

/**
 * Set, clear, or get the runtime server URL override.
 */
export function setServerBaseUrlOverride(url: string) {
  uni.setStorageSync(SERVER_BASE_URL_OVERRIDE_KEY, url)
}

export function clearServerBaseUrlOverride() {
  uni.removeStorageSync(SERVER_BASE_URL_OVERRIDE_KEY)
}

export function getServerBaseUrlOverride(): string | null {
  const value = uni.getStorageSync(SERVER_BASE_URL_OVERRIDE_KEY)
  return value || null
}

export function getLastPage() {
  // getCurrentPages() always has at least one element, so no additional check is needed.
  // const lastPage = getCurrentPages().at(-1)
  // The above approach fails when building for older Android versions, so use this
  // alternative (it still fails despite the src/interceptions/prototype.ts polyfill).
  const pages = getCurrentPages()
  return pages[pages.length - 1]
}

/**
 * Get the path and redirectPath for the current page route.
 * Example path: '/pages/login/index'
 * Example redirectPath: '/pages/demo/base/route-interceptor'
 */
export function currRoute() {
  const lastPage = getLastPage()
  const currRoute = (lastPage as any).$page
  // console.log('lastPage.$page:', currRoute)
  // console.log('lastPage.$page.fullpath:', currRoute.fullPath)
  // console.log('lastPage.$page.options:', currRoute.options)
  // console.log('lastPage.options:', (lastPage as any).options)
  // Testing across platforms showed that only fullPath is reliable.
  const { fullPath } = currRoute as { fullPath: string }
  // console.log(fullPath)
  // Example: /pages/login/index?redirect=%2Fpages%2Fdemo%2Fbase%2Froute-interceptor (mini program).
  // eg: /pages/login/index?redirect=%2Fpages%2Froute-interceptor%2Findex%3Fname%3Dfeige%26age%3D30(h5)
  return getUrlObj(fullPath)
}

function ensureDecodeURIComponent(url: string) {
  if (url.startsWith('%')) {
    return ensureDecodeURIComponent(decodeURIComponent(url))
  }
  return url
}
/**
 * Parse a URL into its path and query.
 * For example, input: /pages/login/index?redirect=%2Fpages%2Fdemo%2Fbase%2Froute-interceptor
 * Output: {path: /pages/login/index, query: {redirect: /pages/demo/base/route-interceptor}}
 */
export function getUrlObj(url: string) {
  const [path, queryStr] = url.split('?')
  // console.log(path, queryStr)

  if (!queryStr) {
    return {
      path,
      query: {},
    }
  }
  const query: Record<string, string> = {}
  queryStr.split('&').forEach((item) => {
    const [key, value] = item.split('=')
    // console.log(key, value)
    query[key] = ensureDecodeURIComponent(value) // Decode consistently to support H5 and WeChat.
  })
  return { path, query }
}
/**
 * Get all pages that require login, including pages in the main package and subpackages.
 * This is designed to be generic: pass a key to filter by; the default is needLogin,
 * used together with route-block.
 * Without a key, return all pages; with a key, filter pages by that key.
 */
export function getAllPages(key = 'needLogin') {
  // Process the main package.
  const mainPages = pages
    .filter(page => !key || page[key])
    .map(page => ({
      ...page,
      path: `/${page.path}`,
    }))

  // Process subpackages.
  const subPages: any[] = []
  subPackages.forEach((subPageObj) => {
    // console.log(subPageObj)
    const { root } = subPageObj

    subPageObj.pages
      .filter(page => !key || page[key])
      .forEach((page: { path: string } & Record<string, any>) => {
        subPages.push({
          ...page,
          path: `/${root}/${page.path}`,
        })
      })
  })
  const result = [...mainPages, ...subPages]
  // console.log(`getAllPages by ${key} result: `, result)
  return result
}

/**
 * Get all pages that require login, including pages in the main package and subpackages.
 * Return only the path array.
 */
export const getNeedLoginPages = (): string[] => getAllPages('needLogin').map(page => page.path)

/**
 * Get all pages that require login, including pages in the main package and subpackages.
 * Return only the path array.
 */
export const needLoginPages: string[] = getAllPages('needLogin').map(page => page.path)

/**
 * Determine the baseUrl to use for the current WeChat Mini Program environment.
 */
export function getEnvBaseUrl() {
  // Prefer the user-configured override address if one exists.
  const override = getServerBaseUrlOverride()
  if (override)
    return override

  // Request base URL (defaults to the environment variable).
  let baseUrl = import.meta.env.VITE_SERVER_BASEURL

  // Some users may need different upload URLs for develop, trial, and release environments
  // in WeChat mini programs; see the example below.
  const VITE_SERVER_BASEURL__WEIXIN_DEVELOP = 'https://ukw0y1.laf.run'
  const VITE_SERVER_BASEURL__WEIXIN_TRIAL = 'https://ukw0y1.laf.run'
  const VITE_SERVER_BASEURL__WEIXIN_RELEASE = 'https://ukw0y1.laf.run'

  // Distinguish WeChat mini-program environments.
  if (isMpWeixin) {
    const {
      miniProgram: { envVersion },
    } = uni.getAccountInfoSync()

    switch (envVersion) {
      case 'develop':
        baseUrl = VITE_SERVER_BASEURL__WEIXIN_DEVELOP || baseUrl
        break
      case 'trial':
        baseUrl = VITE_SERVER_BASEURL__WEIXIN_TRIAL || baseUrl
        break
      case 'release':
        baseUrl = VITE_SERVER_BASEURL__WEIXIN_RELEASE || baseUrl
        break
    }
  }

  return baseUrl
}

/**
 * Determine the UPLOAD_BASEURL to use for the current WeChat Mini Program environment.
 */
export function getEnvBaseUploadUrl() {
  // Request base URL.
  let baseUploadUrl = import.meta.env.VITE_UPLOAD_BASEURL

  const VITE_UPLOAD_BASEURL__WEIXIN_DEVELOP = 'https://ukw0y1.laf.run/upload'
  const VITE_UPLOAD_BASEURL__WEIXIN_TRIAL = 'https://ukw0y1.laf.run/upload'
  const VITE_UPLOAD_BASEURL__WEIXIN_RELEASE = 'https://ukw0y1.laf.run/upload'

  // Distinguish WeChat mini-program environments.
  if (isMpWeixin) {
    const {
      miniProgram: { envVersion },
    } = uni.getAccountInfoSync()

    switch (envVersion) {
      case 'develop':
        baseUploadUrl = VITE_UPLOAD_BASEURL__WEIXIN_DEVELOP || baseUploadUrl
        break
      case 'trial':
        baseUploadUrl = VITE_UPLOAD_BASEURL__WEIXIN_TRIAL || baseUploadUrl
        break
      case 'release':
        baseUploadUrl = VITE_UPLOAD_BASEURL__WEIXIN_RELEASE || baseUploadUrl
        break
    }
  }

  return baseUploadUrl
}

/**
 * 生成SM2密钥对（十六进制格式）
 * @returns {Promise<object>} 包含公钥和私钥的对象
 */
export async function generateSm2KeyPairHex() {
  // 使用sm-crypto库生成SM2密钥对
  const sm2 = await getSm2()
  const keypair = sm2.generateKeyPairHex()

  return {
    publicKey: keypair.publicKey,
    privateKey: keypair.privateKey,
    clientPublicKey: keypair.publicKey, // Client public key.
    clientPrivateKey: keypair.privateKey, // Client private key.
  }
}

/**
 * SM2公钥加密
 * @param {string} publicKey 公钥（十六进制格式）
 * @param {string} plainText 明文
 * @returns {Promise<string>} 加密后的密文（十六进制格式）
 */
export async function sm2Encrypt(publicKey: string, plainText: string): Promise<string> {
  if (!publicKey) {
    throw new Error('Public key cannot be null or undefined')
  }

  if (!plainText) {
    throw new Error('Plain text cannot be empty')
  }

  const sm2 = await getSm2()
  // SM2加密，添加04前缀表示未压缩公钥
  const encrypted = sm2.doEncrypt(plainText, publicKey, 1)
  // Convert to hexadecimal, matching the backend format by adding the 04 prefix.
  const result = `04${encrypted}`

  return result
}

/**
 * SM2私钥解密
 * @param {string} privateKey 私钥（十六进制格式）
 * @param {string} cipherText 密文（十六进制格式）
 * @returns {Promise<string>} 解密后的明文（当前项目内暂无调用点，保留备用）
 */
export async function sm2Decrypt(privateKey: string, cipherText: string): Promise<string> {
  const sm2 = await getSm2()
  // 移除04前缀（与后端保持一致）
  const dataWithoutPrefix = cipherText.startsWith('04') ? cipherText.substring(2) : cipherText
  // Decrypt with SM2.
  return sm2.doDecrypt(dataWithoutPrefix, privateKey, 1)
}

type AnyFunction = (...args: any[]) => any

interface DebouncedFunction extends AnyFunction {
  cancel: () => void
}

/**
 * Debounce a function.
 * @param fn Function to debounce.
 * @param delay Delay in milliseconds; defaults to 500 ms.
 * @param immediate Whether to invoke immediately; defaults to false.
 * @returns The debounced function.
 */
export function debounce<T extends AnyFunction>(
  fn: T,
  delay = 500,
  immediate = false,
): DebouncedFunction {
  let timer: ReturnType<typeof setTimeout> | null = null

  const debounced = function (this: any, ...args: Parameters<T>) {
    if (timer) {
      clearTimeout(timer)
    }

    if (immediate && !timer) {
      fn.apply(this, args)
    }

    timer = setTimeout(() => {
      if (!immediate) {
        fn.apply(this, args)
      }
      timer = null
    }, delay)
  } as DebouncedFunction

  debounced.cancel = () => {
    if (timer) {
      clearTimeout(timer)
      timer = null
    }
  }

  return debounced
}

type DeepCloneTarget = string | number | boolean | null | undefined | object

/**
 * Deep-copy a value.
 * @param target Value to copy.
 * @returns A new copy of the value.
 */
export function deepClone<T extends DeepCloneTarget>(target: T): T {
  if (target === null || typeof target !== 'object') {
    return target
  }

  if (target instanceof Date) {
    return new Date(target.getTime()) as any
  }

  if (Array.isArray(target)) {
    return target.map(item => deepClone(item)) as any
  }

  if (target instanceof Object) {
    const clonedObj = {} as T
    for (const key in target) {
      if (Object.prototype.hasOwnProperty.call(target, key)) {
        (clonedObj as any)[key] = deepClone((target as any)[key])
      }
    }
    return clonedObj
  }

  return target
}
