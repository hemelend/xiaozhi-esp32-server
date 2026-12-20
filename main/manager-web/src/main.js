import 'element-ui/lib/theme-chalk/index.css';
import 'normalize.css/normalize.css'; // A modern alternative to CSS resets
import Vue from 'vue';
import ElementUI from 'element-ui';
import App from './App.vue';
import router from './router';
import store from './store';
import i18n from './i18n';
import locale from 'element-ui/lib/locale'
import './styles/global.scss';
import { register as registerServiceWorker } from './registerServiceWorker';
import featureManager from './utils/featureManager';

// Create event bus for inter-component communication
Vue.prototype.$eventBus = new Vue();

Vue.use(ElementUI);
locale.i18n((key, value) => i18n.t(key, value))

Vue.config.productionTip = false

// Register Service Worker
registerServiceWorker();

// Apply token of localStorage to sync to store on startup, avoid first request after guard release Time
// httpRequest read state.token=null while missing the Autoration head trigger 401 jump login
const cachedToken = localStorage.getItem('token')
if (cachedToken) {
  store.commit('setToken', cachedToken)
}

// Create example of Vue
new Vue({
  router,
  store,
  i18n,
  render: function (h) { return h(App) }
}).$mount('#app')
