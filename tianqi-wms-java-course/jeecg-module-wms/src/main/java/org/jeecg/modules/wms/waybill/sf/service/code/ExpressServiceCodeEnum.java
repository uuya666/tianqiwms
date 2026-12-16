package org.jeecg.modules.wms.waybill.sf.service.code;

import org.jeecg.modules.wms.waybill.sf.service.IServiceCodeStandard;

/**
 * @author Mr.M
 * @version 1.0
 * @description 速运类-快递APIs 接口服务码枚举（本机最小实现，替代 SF-CSIM-EXPRESS-SDK 中的同名枚举）
 * @date 2025/7/14 20:32
 */
public enum ExpressServiceCodeEnum implements IServiceCodeStandard {

    /** 下订单 */
    EXP_RECE_CREATE_ORDER,
    /** 查订单 */
    EXP_RECE_SEARCH_ORDER_RESP,
    /** 订单取消 */
    EXP_RECE_UPDATE_ORDER,
    /** 订单筛选 */
    EXP_RECE_FILTER_ORDER_BSP,
    /** 查路由 */
    EXP_RECE_SEARCH_ROUTES,
    /** 子单号 */
    EXP_RECE_GET_SUB_MAILNO,
    /** 查运费 */
    EXP_RECE_QUERY_SFWAYBILL,
    /** 注册路由 */
    EXP_RECE_REGISTER_ROUTE,
    /** 退货下单 */
    EXP_RECE_CREATE_REVERSE_ORDER,
    /** 退货消单 */
    EXP_RECE_CANCEL_REVERSE_ORDER,
    /** 截单转寄 */
    EXP_RECE_WANTED_INTERCEPT,
    /** 时效标准及价格查询 */
    EXP_RECE_QUERY_DELIVERTM,
    /** 面单打印 */
    COM_RECE_CLOUD_PRINT_WAYBILLS,
    /** 路由上传 */
    EXP_RECE_UPLOAD_ROUTE,
    /** 预计派送时间查询 */
    EXP_RECE_SEARCH_PROMITM,
    /** 揽件服务时间查询 */
    EXP_EXCE_CHECK_PICKUP_TIME,
    /** 运单号合法性校验 */
    EXP_RECE_VALIDATE_WAYBILLNO,
    ;

    @Override
    public String getServiceCode() {
        return name();
    }
}
