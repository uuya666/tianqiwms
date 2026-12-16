<template>
  <div class="p-4">
    <div class="md:flex">
      <template v-for="(item, index) in growCardList" :key="item.title">
        <Card
          size="small"
          :loading="loading"
          :title="item.title"
          class="md:w-1/4 w-full !md:mt-0 !mt-4"
          :class="[index + 1 < 4 && '!md:mr-4']"
          :canExpan="false"
        >
          <template #extra>
            <Tag color="green">{{ item.action }}</Tag>
          </template>

          <div class="py-4 px-4 flex justify-between">
            <CountTo prefix="" :startVal="1" :endVal="item.value" class="text-2xl" />
            <Icon :icon="item.icon" :size="40" />
          </div>

          <div class="p-2 px-4 flex justify-between">
            <span>今日已处理</span>
            <CountTo prefix="" :startVal="1" :endVal="item.total" />
          </div>
        </Card>
      </template>
    </div>


    <a-card :loading="loading" :bordered="false" :body-style="{ padding: '0' }">
      <div class="salesCard">
        <a-tabs default-active-key="1" size="large" :tab-bar-style="{ marginBottom: '24px', paddingLeft: '16px' }">

          <a-tab-pane loading="true" tab="入库趋势" key="1">
            <a-row>
              <a-col :xl="16" :lg="12" :md="12" :sm="24" :xs="24">
                <Bar :chartData="inOrderBarData" :option="{ title: { text: '', textStyle: { fontWeight: 'lighter' } } }" height="40vh" :seriesColor="seriesColor"  />
              </a-col>
              <a-col :xl="8" :lg="12" :md="12" :sm="24" :xs="24">
                <RankList title="货主出库排行榜" :list="rankList" />
              </a-col>
            </a-row>
          </a-tab-pane>
          <a-tab-pane tab="出库趋势" key="2">
            <a-row>
              <a-col :xl="16" :lg="12" :md="12" :sm="24" :xs="24">
                <Bar :chartData="outOrderBarData" :option="{ title: { text: '', textStyle: { fontWeight: 'lighter' } } }" height="40vh" :seriesColor="seriesColor" />
              </a-col>
              <a-col :xl="8" :lg="12" :md="12" :sm="24" :xs="24">
                <RankList title="货主出库排行榜" :list="rankList" />
              </a-col>
            </a-row>
          </a-tab-pane>
        </a-tabs>
      </div>
    </a-card>


    <a-row>
      <a-col :span="24">
        <a-card :loading="loading" :class="{ 'anty-list-cust': true }" :bordered="false">
          <a-tabs v-model:activeKey="indexBottomTab" size="large" :tab-bar-style="{ marginBottom: '24px', paddingLeft: '16px' }">

            <a-tab-pane tab="库存预警" key="1">
              <a-table
                :dataSource="warningList"
                size="default"
                rowKey="id"
                :columns="warningColumns"
                :pagination="false"
                :loading="warningLoading"
              >
                <template #bodyCell="{ column, record }">
                  <template v-if="column.dataIndex === 'warningType'">
                    <Tag :color="record.warningType === 'EXPIRED' ? 'red' : 'orange'">
                      {{ record.warningType === 'EXPIRED' ? '已过期' : '临期' }}
                    </Tag>
                  </template>
                  <template v-else-if="column.dataIndex === 'daysToExpiry'">
                    <span :style="{ color: record.daysToExpiry < 0 ? '#ff4d4f' : undefined }">
                      {{ record.daysToExpiry < 0 ? `已超期 ${Math.abs(record.daysToExpiry)} 天` : `剩余 ${record.daysToExpiry} 天` }}
                    </span>
                  </template>
                </template>
              </a-table>
            </a-tab-pane>

          </a-tabs>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>
<script lang="ts" setup>
import { ref, computed } from 'vue';
  import { useRootSetting } from '/@/hooks/setting/useRootSetting';
  import { CountTo } from '/@/components/CountTo/index';
  import { Icon } from '/@/components/Icon';
  import { Tag, Card } from 'ant-design-vue';

  import Bar from '/@/components/chart/Bar.vue';
  import RankList from '/@/components/chart/RankList.vue';
import { defHttp } from '@/utils/http/axios';
import { useMessage } from '@/hooks/web/useMessage';

  const { createMessage } = useMessage();
  const loading = ref(true);
  const { getThemeColor } = useRootSetting();

  /** 待办任务卡片，结构与后端 TodoTask 保持一致 */
  const growCardList = ref([
    {
      title: '待收货任务',
      icon: 'visit-count|svg',
      value: 0,
      total: 0,
      action: '当天',
    },
    {
      title: '待上架任务',
      icon: 'total-sales|svg',
      value: 0,
      total: 0,
      action: '当天',
    },
    {
      title: '待拣货任务',
      icon: 'download-count|svg',
      value: 0,
      total: 0,
      action: '当天',
    },
    {
      title: '待发货数',
      icon: 'transaction|svg',
      value: 0,
      total: 0,
      action: '当天',
    },
  ]);

  /** 趋势图与排行榜数据，由接口返回后覆盖 */
  const inOrderBarData = ref<{ name: string; value: number }[]>([]);
  const outOrderBarData = ref<{ name: string; value: number }[]>([]);
  const rankList = ref<{ name: string; total: number }[]>([]);

  /** 库存预警列表 */
  const warningList = ref<Recordable[]>([]);
  const warningLoading = ref(false);
  const warningColumns = [
    { title: '商品名称', dataIndex: 'productName', align: 'center' },
    { title: '商品编码', dataIndex: 'productCode', align: 'center' },
    { title: '货主', dataIndex: 'ownerName', align: 'center' },
    { title: '储位', dataIndex: 'locationCode', align: 'center' },
    { title: '批次号', dataIndex: 'batchNumber', align: 'center' },
    { title: '在库数量', dataIndex: 'stockQuantity', align: 'center' },
    { title: '到期日', dataIndex: 'expiryDate', align: 'center' },
    { title: '预警状态', dataIndex: 'warningType', align: 'center' },
    { title: '剩余天数', dataIndex: 'daysToExpiry', align: 'center' },
  ];

  const seriesColor = computed(() => {
    return getThemeColor.value;
  });

  const indexBottomTab = ref('1');

  /**
   * 加载待办任务
   */
  async function todoTaskList() {
    const result = await defHttp.get({ url: '/bigscreen/todo-tasks' });
    if (result && result.length > 0) {
      growCardList.value = result;
    }
  }

  /**
   * 加载入库趋势
   */
  async function inOrderData() {
    const result = await defHttp.get({ url: '/bigscreen/in-order-trend' });
    if (result && result.length > 0) {
      inOrderBarData.value = result;
    }
  }

  /**
   * 加载出库趋势
   */
  async function outOrderData() {
    const result = await defHttp.get({ url: '/bigscreen/out-order-trend' });
    if (result && result.length > 0) {
      outOrderBarData.value = result;
    }
  }

  /**
   * 加载货主出库排行榜
   */
  async function rankListData() {
    const result = await defHttp.get({ url: '/bigscreen/owner-out-rank' });
    if (result && result.length > 0) {
      rankList.value = result;
    }
  }

  /**
   * 加载库存预警（已过期 + 临期）
   */
  async function inventoryWarningData() {
    warningLoading.value = true;
    try {
      const result = await defHttp.get({ url: '/bigscreen/inventory-warnings' });
      warningList.value = result || [];
    } finally {
      warningLoading.value = false;
    }
  }

  /**
   * 重新加载全部大屏数据（切换仓库时由父组件调用）
   * 单个接口失败不影响其它模块展示
   */
  async function loadAll() {
    loading.value = true;
    const tasks = [
      todoTaskList(),
      inOrderData(),
      outOrderData(),
      rankListData(),
      inventoryWarningData(),
    ];
    const results = await Promise.allSettled(tasks);
    const failed = results.filter((item) => item.status === 'rejected');
    if (failed.length > 0) {
      console.error('大屏数据加载失败', failed);
      createMessage.error('部分大屏数据加载失败，请稍后重试');
    }
    loading.value = false;
  }

  loadAll();

  // 暴露方法给父组件
  defineExpose({
    todoTaskList,
    inOrderData,
    outOrderData,
    rankListData,
    inventoryWarningData,
    loadAll,
  });
</script>

<style lang="less" scoped>
   .infoArea {
    display: flex;
    justify-content: space-between;
    padding: 0 10%;
    .head-info.center {
      padding: 0;
    }
    .head-info {
      min-width: 0;
    }
  }
  .circle-cust {
    position: relative;
    top: 28px;
    left: -100%;
  }

  .extra-wrapper {
    line-height: 55px;
    padding-right: 24px;

    .extra-item {
      display: inline-block;
      margin-right: 24px;

      a {
        margin-left: 24px;
      }
    }
  }

  /* 首页访问量统计 */
  .head-info {
    position: relative;
    text-align: left;
    padding: 0 32px 0 0;
    min-width: 125px;

    &.center {
      text-align: center;
      padding: 0 32px;
    }

    span {
      color: rgba(0, 0, 0, 0.45);
      display: inline-block;
      font-size: 0.95rem;
      line-height: 42px;
      margin-bottom: 4px;
    }

    p {
      line-height: 42px;
      margin: 0;

      a {
        font-weight: 600;
        font-size: 1rem;
      }
    }
  }
  .ant-card {
    ::v-deep(.ant-card-head-title) {
      font-weight: normal;
    }
  }
</style>
