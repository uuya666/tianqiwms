package org.jeecg.modules.wms.waybill.sf.service;

import lombok.extern.slf4j.Slf4j;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * @author Mr.M
 * @version 1.0
 * @description 顺丰丰桥接口签名工具类（本机最小实现，替代 SF-CSIM-EXPRESS-SDK 中的同名类，算法与官方SDK一致）
 * @date 2025/7/14 20:32
 */
@Slf4j
public class CallExpressServiceTools {

    private static final CallExpressServiceTools INSTANCE = new CallExpressServiceTools();

    private static final char[] HEX_DIGITS = {
            '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
    };

    private CallExpressServiceTools() {
    }

    /**
     * 获取工具类实例（与官方SDK用法一致）
     */
    public static CallExpressServiceTools getInstance() {
        return INSTANCE;
    }

    /**
     * 生成数字签名（校验码）
     * <p>
     * 签名规则：Base64(MD5(消息报文 + 时间戳 + 校验码))
     * 与顺丰丰桥官方 SDK CallExpressServiceTools.getMsgDigest 算法一致
     *
     * @param input     消息报文 msgData
     * @param timeStamp 时间戳
     * @param checkword 丰桥平台获取的校验码
     * @return 数字签名
     */
    public String getMsgDigest(String input, String timeStamp, String checkword) throws UnsupportedEncodingException {
        String plainText = input + timeStamp + checkword;
        byte[] md5 = md5(plainText.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(md5);
    }

    /**
     * 组装接口默认的报文数据（官方SDK从内置json模板读取，本机实现无模板，返回空对象）
     */
    public String packageMsgData(IServiceCodeStandard serviceCode) throws UnsupportedEncodingException {
        log.warn("packageMsgData 未内置丰桥报文模板, serviceCode={}, 请自行构造msgData", serviceCode.getServiceCode());
        return "{}";
    }

    /**
     * MD5 摘要（16字节），与 JDK MessageDigest "MD5" 结果一致
     */
    private static byte[] md5(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return digest.digest(bytes);
        } catch (Exception e) {
            throw new RuntimeException("MD5 摘要计算失败", e);
        }
    }

    /**
     * 字节数组转16进制字符串（备用，与官方SDK的编码风格保持一致）
     */
    public static String encodeHex(byte[] bytes) {
        StringBuilder buffer = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            buffer.append(HEX_DIGITS[(b & 0xf0) >> 4]);
            buffer.append(HEX_DIGITS[b & 0x0f]);
        }
        return buffer.toString();
    }
}
