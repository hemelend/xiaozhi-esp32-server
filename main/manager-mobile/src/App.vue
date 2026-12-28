<script setup lang="ts">
import { onHide, onLaunch, onShow } from '@dcloudio/uni-app'
import { onMounted, watch } from 'vue'
import { usePageAuth } from '@/hooks/usePageAuth'
import { t } from '@/i18n'
import { useConfigStore } from '@/store'
import { useLangStore } from '@/store/lang'
import 'abortcontroller-polyfill/dist/abortcontroller-polyfill-only'

usePageAuth()

const configStore = useConfigStore()
const langStore = useLangStore()

onLaunch(() => {
  console.log('App Launch')
  configStore.fetchPublicConfig().catch((error) => {
    console.error('Failed to fetch public configuration:', error)
  })
})
onShow(() => {
  console.log('App Show')
  setTimeout(() => {
    updateTabBarText()
  }, 100)
})

function updateTabBarText() {
  try {
    uni.setTabBarItem({
      index: 0,
      text: t('tabBar.home'),
      success: () => {},
      fail: (err) => {
        console.log('Failed to set Home tab bar text:', err)
      },
    })

    uni.setTabBarItem({
      index: 1,
      text: t('tabBar.deviceConfig'),
      success: () => {},
      fail: (err) => {
        console.log('Failed to set Network Config tab bar text:', err)
      },
    })

    uni.setTabBarItem({
      index: 2,
      text: t('tabBar.settings'),
      success: () => {},
      fail: (err) => {
        console.log('Failed to set System tab bar text:', err)
      },
    })
  }
  catch (error) {
    console.log('Error updating tab bar text:', error)
  }
}
onMounted(() => {
  watch(() => langStore.currentLang, () => {
    console.log('Language changed; updating tab bar text')
    updateTabBarText()
  })
})

onHide(() => {
  console.log('App Hide')
})
</script>

<style lang="scss">
swiper,
scroll-view {
  flex: 1;
  height: 100%;
  overflow: hidden;
}

image {
  width: 100%;
  height: 100%;
  vertical-align: middle;
}
</style>
