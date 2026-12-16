<template>
  <BasicModal v-bind="$attrs" @register="registerModal" title="打印" :minHeight="200" :showCancelBtn="false" :showOkBtn="false" :height="88" :destroyOnClose="true">
    <!--单选，web打印，Lodop打印-->
    <a-radio-group v-model:value="printType">
      <a-radio value="web">web打印</a-radio>
      <a-radio value="lodop">lodop打印</a-radio>
    </a-radio-group>
    <!--打印按钮-->
    <a-button type="primary" @click="print">打印</a-button>
  </BasicModal>
</template>
<script lang="ts" setup>
import { ref } from 'vue';
import { BasicModal, useModalInner } from '/@/components/Modal';
import { getLodop } from '/@/assets/LodopFuncs'; //导入模块
import { wmsOutOrdersItemsData } from '../WmsOutOrders.api';
import { hiprint } from 'sv-print';
import outorderPanel from '/@/views/printTemplate/outorder-panel';

const printType = ref('web');
const printData = ref({});
//表单赋值
const [registerModal] = useModalInner(async (data) => {
  //请求出库单明细列表
  const values = await wmsOutOrdersItemsData({ id: data.record.id });
  console.log('出库单明细列表', values);
  setPrintData({ ...data.record, table: values.result });
});

//向打印数据赋值方法
function setPrintData(record) {
  console.log('打印数据', record);
  printData.value = record;
  printData.value.url = 'http://www.baidu.com';
  //仓库名称：优先取warehouseName，否则取字典翻译字段兜底
  if (!printData.value.warehouseName) {
    printData.value.warehouseName = printData.value.warehouseId_dictText || '';
  }
  //货主名称：优先取ownerName，否则取字典翻译字段兜底
  if (!printData.value.ownerName) {
    printData.value.ownerName = printData.value.ownerId_dictText || '';
  }
  //给printData.value.table的orderIndex序号赋值，并规整明细字段
  if (printData.value.table) {
    printData.value.table.forEach((item, index) => {
      item.orderIndex = index + 1;
      //商品编码：优先取productCode，否则取商品id兜底
      if (!item.productCode) {
        item.productCode = item.skuId || '';
      }
      //批次号：兼容batchNumber/batchNo两种字段
      if (item.batchNumber === undefined || item.batchNumber === null) {
        item.batchNumber = item.batchNo || '';
      }
    });
  }
}
//web打印
function printWeb() {
  // 加载模板对象
  const hiprintTemplate = new hiprint.PrintTemplate({
    template: outorderPanel, // 模板json对象
  });
  hiprintTemplate.print(printData.value, {}, {
    styleHandler: () => {
      return '<link href="https://jzo2o-oss.oss-cn-hangzhou.aliyuncs.com/upload/test/print-lock_1754485170237.css" media="print" rel="stylesheet">';
    },
  });
}
//Lodop打印
function printLodop() {
  // 创建模板对象
  const hiprintTemplate = new hiprint.PrintTemplate({
    template: outorderPanel, // 模板json对象
  });
  const jqueryObj = hiprintTemplate.getHtml(printData.value);
  const html = jqueryObj.html();
  //样式
  const style = '<style > table, th, td { border: 1px solid black;  }  .hiprint-printPaper { position: relative; padding: 0 0 0 0; page-break-after: always; overflow-x: hidden;overflow: hidden; }</style>';
  var strFormHtml = style + '<body>' + html + '</body>';
  let LODOP = getLodop(); //调用getLodop获取LODOP对象
  //打印任务名称
  LODOP.PRINT_INIT('');
  //100%用于分页
  LODOP.ADD_PRINT_HTM(1, 1, 350, '100%', strFormHtml);
  LODOP.PREVIEW();
}
async function print() {
  //如果选择web则调用web打印方法，否则 调用 lodop打印方法
  if (printType.value === 'web') {
    printWeb();
  } else {
    printLodop();
  }
}
</script>
<style id="outorder-print-style">
@media print {
  table {
    border-collapse: collapse;
  }
  table, th, td {
    border: 1px solid black;
  }
}
</style>
