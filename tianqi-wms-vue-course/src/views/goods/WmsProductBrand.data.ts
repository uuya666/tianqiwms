import { BasicColumn } from '/@/components/Table';
import { FormSchema } from '/@/components/Table';
import { render } from '/@/utils/common/renderUtils';
import { useGlobSetting } from '/@/hooks/setting';
const glob = useGlobSetting();

//列表数据
export const columns: BasicColumn[] = [
  {
    title: '品牌名称',
    align: 'center',
    dataIndex: 'name',
  },
  {
    title: '品牌logo',
    align: 'center',
    dataIndex: 'logo',
    customRender: ({ text }) => {
      if (!text) {
        return text;
      }
      // 兼容历史数据：此前可能把文件预览地址前缀当成图片地址存进了库里，先剥掉
      const paths = String(text)
        .split(',')
        .map((item) => (glob.viewUrl && item.startsWith(glob.viewUrl) ? item.replace(glob.viewUrl, '') : item));
      // renderImage 内部会通过 getFileAccessHttpUrl 拼接静态资源前缀，此处不要再手动拼接
      return render.renderImage({ text: paths.join(',') });
    },
  },
  {
    title: '状态',
    align: 'center',
    dataIndex: 'status_dictText',
  },
];
//查询数据
export const searchFormSchema: FormSchema[] = [];
//表单数据
export const formSchema: FormSchema[] = [
  {
    label: '品牌名称',
    field: 'name',
    component: 'Input',
    dynamicRules: () => {
      return [{ required: true, message: '请输入品牌名称!' }];
    },
  },
  {
    label: '品牌logo',
    field: 'logo',
    component: 'JImageUpload',
  },
  {
    label: '状态',
    field: 'status',
    component: 'JDictSelectTag',
    componentProps: {
      dictCode: 'wms_status',
    },
    dynamicRules: () => {
      return [{ required: true, message: '请输入状态!' }];
    },
  },
  // TODO 主键隐藏字段，目前写死为ID
  {
    label: '',
    field: 'id',
    component: 'Input',
    show: false,
  },
];

// 高级查询数据
export const superQuerySchema = {
  name: { title: '品牌名称', order: 0, view: 'text', type: 'string' },
  logo: { title: '品牌logo', order: 1, view: 'text', type: 'string' },
  status: { title: '状态', order: 2, view: 'text', type: 'string' },
};

/**
 * 流程表单调用这个方法获取formSchema
 * @param param
 */
export function getBpmFormSchema(_formData): FormSchema[] {
  // 默认和原始表单保持一致 如果流程中配置了权限数据，这里需要单独处理formSchema
  return formSchema;
}
