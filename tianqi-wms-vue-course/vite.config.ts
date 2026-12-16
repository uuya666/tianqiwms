import type { UserConfig, ConfigEnv } from 'vite';
import pkg from './package.json';
import dayjs from 'dayjs';
import { loadEnv } from 'vite';
import { resolve } from 'path';
import { generateModifyVars } from './build/generate/generateModifyVars';
import { createProxy } from './build/vite/proxy';
import { wrapperEnv } from './build/utils';
import { createVitePlugins } from './build/vite/plugin';
import { OUTPUT_DIR } from './build/constant';

function pathResolve(dir: string) {
  return resolve(process.cwd(), '.', dir);
}

const { dependencies, devDependencies, name, version } = pkg;
const __APP_INFO__ = {
  pkg: { dependencies, devDependencies, name, version },
  lastBuildTime: dayjs().format('YYYY-MM-DD HH:mm:ss'),
};

export default ({ command, mode }: ConfigEnv): UserConfig => {
  const root = process.cwd();

  const env = loadEnv(mode, root);

  // The boolean type read by loadEnv is a string. This function can be converted to boolean type
  const viteEnv = wrapperEnv(env);

  const { VITE_PORT, VITE_PUBLIC_PATH, VITE_PROXY } = viteEnv;

  const isBuild = command === 'build';

  const serverOptions: Recordable = {}

  // ----- [begin] 【JEECG作为乾坤子应用】 -----
  const {VITE_GLOB_QIANKUN_MICRO_APP_NAME, VITE_GLOB_QIANKUN_MICRO_APP_ENTRY} = viteEnv;
  const isQiankunMicro = VITE_GLOB_QIANKUN_MICRO_APP_NAME != null && VITE_GLOB_QIANKUN_MICRO_APP_NAME !== '';
  if (isQiankunMicro && !isBuild) {
    serverOptions.cors = true;
    serverOptions.origin = VITE_GLOB_QIANKUN_MICRO_APP_ENTRY!.split('/').slice(0, 3).join('/');
  }
  // ----- [end] 【JEECG作为乾坤子应用】 -----

  return {
    base: isQiankunMicro ? VITE_GLOB_QIANKUN_MICRO_APP_ENTRY : VITE_PUBLIC_PATH,
    root,
    resolve: {
      alias: [
        {
          find: 'vue-i18n',
          replacement: 'vue-i18n/dist/vue-i18n.cjs.js',
        },
        // /@/xxxx => src/xxxx
        {
          find: /\/@\//,
          replacement: pathResolve('src') + '/',
        },
        // /#/xxxx => types/xxxx
        {
          find: /\/#\//,
          replacement: pathResolve('types') + '/',
        },
        {
          find: /@\//,
          replacement: pathResolve('src') + '/',
        },
        // /#/xxxx => types/xxxx
        {
          find: /#\//,
          replacement: pathResolve('types') + '/',
        },
      ],
    },
    server: {
      // Listening on all local IPs
      host: true,
      // @ts-ignore
      https: false,
      port: VITE_PORT,
      // Load proxy configuration from .env
      proxy: createProxy(VITE_PROXY),
      // 合并 server 配置
      ...serverOptions,
    },
    build: {
      minify: 'esbuild',
      target: 'es2015',
      cssTarget: 'chrome80',
      outDir: OUTPUT_DIR,
      rollupOptions: {
        // 关闭除屑优化，防止删除重要代码，导致打包后功能出现异常
        treeshake: false,
        output: {
          chunkFileNames: 'js/[name]-[hash].js', // 引入文件名的名称
          entryFileNames: 'js/[name]-[hash].js', // 包的入口文件名称
          // manualChunks配置 (依赖包从大到小排列)
          manualChunks: {
            // vue vue-router合并打包
            'vue-vendor': ['vue', 'vue-router'],
            'antd-vue-vendor': ['ant-design-vue','@ant-design/icons-vue','@ant-design/colors'],
            'vxe-table-vendor': ['vxe-table','vxe-table-plugin-antd','xe-utils'],
            'emoji-mart-vue-fast': ['emoji-mart-vue-fast'],
            'china-area-data-vendor': ['china-area-data']
          },
        },
      },
      // 关闭brotliSize显示可以稍微减少打包时间
      reportCompressedSize: false,
      // 提高超大静态资源警告大小
      chunkSizeWarningLimit: 2000,
    },
    esbuild: {
      //清除全局的console.log和debug
      drop: isBuild ? ['console', 'debugger'] : [],
    },
    define: {
      // setting vue-i18-next
      // Suppress warning
      __INTLIFY_PROD_DEVTOOLS__: false,
      __APP_INFO__: JSON.stringify(__APP_INFO__),
    },
    css: {
      preprocessorOptions: {
        less: {
          modifyVars: generateModifyVars(),
          javascriptEnabled: true,
        },
      },
    },

    // The vite plugin used by the project. The quantity is large, so it is separately extracted and managed
    // 预加载构建配置（首屏性能)
    plugins: createVitePlugins(viteEnv, isBuild, isQiankunMicro),
    optimizeDeps: {
      // 关闭运行中按需发现依赖：一旦发现新依赖会触发重新预构建，
      // 而提交优化结果时需批量删除旧缓存目录，在受限环境下会导致 dev server 崩溃。
      // 因此改为显式列出全部依赖（见下方 include），启动时一次性预构建完成。
      noDiscovery: true,
      include: [
        'vue',
        'ant-design-vue',
        'ant-design-vue/es/locale/zh_CN',
        'dayjs',
        'dayjs/locale/zh-cn',
        'dayjs/plugin/relativeTime',
        'dayjs/plugin/customParseFormat',
        'pinia',
        'vue-router',
        'vue-i18n',
        'nprogress',
        'axios',
        'lodash-es',
        '@vueuse/core',
        '@vue/shared',
        '@ant-design/colors',
        '@ant-design/icons-vue',
        '@rys-fe/vite-plugin-theme/es/client',
        '@rys-fe/vite-plugin-theme/es/colorUtils',
        'vite-plugin-qiankun/dist/helper',
        'emoji-mart-vue-fast/src',
        'tinymce/tinymce',
        '@tinymce/tinymce-vue',
        'tinymce/themes/silver',
        'tinymce/icons/default/icons',
        'tinymce/models/dom',
        'tinymce/plugins/fullscreen',
        'tinymce/plugins/link',
        'tinymce/plugins/lists',
        'tinymce/plugins/preview',
        'tinymce/plugins/image',
        'codemirror',
        'codemirror/mode/javascript/javascript.js',
        'codemirror/mode/css/css.js',
        'codemirror/mode/xml/xml.js',
        'codemirror/mode/clike/clike.js',
        'codemirror/mode/markdown/markdown.js',
        'codemirror/mode/python/python.js',
        'codemirror/mode/r/r.js',
        'codemirror/mode/shell/shell.js',
        'codemirror/mode/sql/sql.js',
        'codemirror/mode/swift/swift.js',
        'codemirror/mode/vue/vue.js',
        'codemirror/addon/fold/foldcode.js',
        'codemirror/addon/fold/brace-fold.js',
        'codemirror/addon/fold/comment-fold.js',
        'codemirror/addon/fold/indent-fold.js',
        'codemirror/addon/fold/foldgutter.js',
        'codemirror/addon/selection/active-line.js',
        'codemirror/addon/hint/show-hint.js',
        'codemirror/addon/hint/anyword-hint.js',
        'codemirror/addon/edit/matchbrackets',
        'codemirror/addon/display/placeholder.js',
        'echarts/core',
        'echarts/charts',
        'echarts/components',
        'echarts/renderers',
        'vxe-table',
        'vxe-table-plugin-antd',
        'xe-utils',
        'vue-types',
        'path-to-regexp',
        'big.js',
        'md5',
        'qs',
        'sortablejs',
        'dom-align',
        '@vant/area-data',
        '@iconify/iconify',
        'qrcode',
        'cron-parser',
        '@zxcvbn-ts/core',
        'resize-observer-polyfill',
        'crypto-js/aes',
        'crypto-js/enc-utf8',
        'crypto-js/pad-pkcs7',
        'crypto-js/mode-ecb',
        'crypto-js/md5',
        'crypto-js/enc-base64',
      ],
      esbuildOptions: {
        target: 'es2020',
      },
      exclude: [
        //升级vite4后，需要排除online依赖
        '@jeecg/online',
        '@jeecg/aiflow',
      ],
    },
  };
};
