import { getEnvBaseUrl } from './index'
import { toast } from './toast'

/**
 * Example usage of the file-upload hook.
 * @example
 * const { loading, error, data, progress, run } = useUpload<IUploadResult>(
 *   uploadUrl,
 *   {},
 *   {
 *     maxSize: 5, // Maximum size: 5 MB.
 *     sourceType: ['album'], // Select from the album only.
 *   },
 * )
 */

/**
 * URL configuration for file uploads.
 */
export const uploadFileUrl = {
  /** User avatar upload URL (dynamically reads the active BaseURL). */
  get USER_AVATAR() {
    return `${getEnvBaseUrl()}/user/avatar`
  },
}

/**
 * General-purpose file upload function (accepts a file path directly).
 * @param url upload URL
 * @param filePath local file path
 * @param formData additional form data
 * @param options upload options
 */
export function useFileUpload<T = string>(url: string, filePath: string, formData: Record<string, any> = {}, options: Omit<UploadOptions, 'sourceType' | 'sizeType' | 'count'> = {}) {
  return useUpload<T>(
    url,
    formData,
    {
      ...options,
      sourceType: ['album'],
      sizeType: ['original'],
    },
    filePath,
  )
}

export interface UploadOptions {
  /** Maximum number of images to select (default: 1). */
  count?: number
  /** Image size: original or compressed. */
  sizeType?: Array<'original' | 'compressed'>
  /** Image source: album or camera. */
  sourceType?: Array<'album' | 'camera'>
  /** File size limit in MB. */
  maxSize?: number //
  /** Upload progress callback. */
  onProgress?: (progress: number) => void
  /** Upload success callback. */
  onSuccess?: (res: Record<string, any>) => void
  /** Upload failure callback. */
  onError?: (err: Error | UniApp.GeneralCallbackResult) => void
  /** Upload completion callback (called whether the upload succeeds or fails). */
  onComplete?: () => void
}

/**
 * File upload hook.
 * @template T type of the data returned after a successful upload
 * @param url upload URL
 * @param formData additional form data
 * @param options upload options
 * @returns upload state and control object
 */
export function useUpload<T = string>(url: string, formData: Record<string, any> = {}, options: UploadOptions = {},
  /** Pass a file path directly, bypassing the selector. */
  directFilePath?: string) {
  /** Whether an upload is in progress. */
  const loading = ref(false)
  /** Whether an upload has failed. */
  const error = ref(false)
  /** Response data after a successful upload. */
  const data = ref<T>()
  /** Upload progress (0–100). */
  const progress = ref(0)

  /** Destructure upload options and set defaults. */
  const {
    /** Maximum number of images to select. */
    count = 1,
    /** Selected image size. */
    sizeType = ['original', 'compressed'],
    /** Image source. */
    sourceType = ['album', 'camera'],
    /** File size limit (MB). */
    maxSize = 10,
    /** Progress callback. */
    onProgress,
    /** Success callback. */
    onSuccess,
    /** Failure callback. */
    onError,
    /** Completion callback. */
    onComplete,
  } = options

  /**
   * Check whether the file exceeds the size limit.
   * @param size file size in bytes
   * @returns whether the check passed
   */
  const checkFileSize = (size: number) => {
    const sizeInMB = size / 1024 / 1024
    if (sizeInMB > maxSize) {
      toast.warning(`File size cannot exceed${maxSize}MB`)
      return false
    }
    return true
  }
  /**
   * Trigger file selection and upload.
   * Use a different selector depending on the platform:
   * - WeChat Mini Programs use chooseMedia.
   * - Other platforms use chooseImage.
   */
  const run = () => {
    if (directFilePath) {
      // Use the provided file path directly.
      loading.value = true
      progress.value = 0
      uploadFile<T>({
        url,
        tempFilePath: directFilePath,
        formData,
        data,
        error,
        loading,
        progress,
        onProgress,
        onSuccess,
        onError,
        onComplete,
      })
      return
    }

    // #ifdef MP-WEIXIN
    // Use the chooseMedia API in the WeChat Mini Program environment.
    uni.chooseMedia({
      count,
      mediaType: ['image'], // Images only.
      sourceType,
      success: (res) => {
        const file = res.tempFiles[0]
        // Check whether the file is within the size limit.
        if (!checkFileSize(file.size))
          return

        // Start the upload.
        loading.value = true
        progress.value = 0
        uploadFile<T>({
          url,
          tempFilePath: file.tempFilePath,
          formData,
          data,
          error,
          loading,
          progress,
          onProgress,
          onSuccess,
          onError,
          onComplete,
        })
      },
      fail: (err) => {
        console.error('Failed to select media file:', err)
        error.value = true
        onError?.(err)
      },
    })
    // #endif

    // #ifndef MP-WEIXIN
    // Use the chooseImage API outside the WeChat Mini Program environment.
    uni.chooseImage({
      count,
      sizeType,
      sourceType,
      success: (res) => {
        console.log('Image selected successfully:', res)

        // Start the upload.
        loading.value = true
        progress.value = 0
        uploadFile<T>({
          url,
          tempFilePath: res.tempFilePaths[0],
          formData,
          data,
          error,
          loading,
          progress,
          onProgress,
          onSuccess,
          onError,
          onComplete,
        })
      },
      fail: (err) => {
        console.error('Failed to select image:', err)
        error.value = true
        onError?.(err)
      },
    })
    // #endif
  }

  return { loading, error, data, progress, run }
}

/**
 * File upload options.
 * @template T type of the data returned after a successful upload
 */
interface UploadFileOptions<T> {
  /** Upload URL. */
  url: string
  /** Temporary file path. */
  tempFilePath: string
  /** Additional form data. */
  formData: Record<string, any>
  /** Response data after a successful upload. */
  data: Ref<T | undefined>
  /** Whether the upload has failed. */
  error: Ref<boolean>
  /** Whether an upload is in progress. */
  loading: Ref<boolean>
  /** Upload progress (0–100). */
  progress: Ref<number>
  /** Upload progress callback. */
  onProgress?: (progress: number) => void
  /** Upload success callback. */
  onSuccess?: (res: Record<string, any>) => void
  /** Upload failure callback. */
  onError?: (err: Error | UniApp.GeneralCallbackResult) => void
  /** Upload completion callback. */
  onComplete?: () => void
}

/**
 * Perform a file upload.
 * @template T type of the data returned after a successful upload
 * @param options upload options
 */
function uploadFile<T>({
  url,
  tempFilePath,
  formData,
  data,
  error,
  loading,
  progress,
  onProgress,
  onSuccess,
  onError,
  onComplete,
}: UploadFileOptions<T>) {
  try {
    // Create the upload task.
    const uploadTask = uni.uploadFile({
      url,
      filePath: tempFilePath,
      name: 'file', // Key associated with the file.
      formData,
      header: {
        // On H5, do not set Content-Type manually; let the browser handle multipart data.
        // #ifndef H5
        'Content-Type': 'multipart/form-data',
        // #endif
      },
      // Ensure the file name is valid.
      success: (uploadFileRes) => {
        console.log('File uploaded successfully:', uploadFileRes)
        try {
          // Parse the response data.
          const { data: _data } = JSON.parse(uploadFileRes.data)
          // Upload succeeded.
          data.value = _data as T
          onSuccess?.(_data)
        }
        catch (err) {
          // Response parsing failed.
          console.error('Failed to parse upload response:', err)
          error.value = true
          onError?.(new Error('Failed to parse upload response'))
        }
      },
      fail: (err) => {
        // The upload request failed.
        console.error('Failed to upload file:', err)
        error.value = true
        onError?.(err)
      },
      complete: () => {
        // Runs whether the upload succeeds or fails.
        loading.value = false
        onComplete?.()
      },
    })

    // Listen for upload progress.
    uploadTask.onProgressUpdate((res) => {
      progress.value = res.progress
      onProgress?.(res.progress)
    })
  }
  catch (err) {
    // Failed to create the upload task.
    console.error('Failed to create upload task:', err)
    error.value = true
    loading.value = false
    onError?.(new Error('Failed to create upload task'))
  }
}
