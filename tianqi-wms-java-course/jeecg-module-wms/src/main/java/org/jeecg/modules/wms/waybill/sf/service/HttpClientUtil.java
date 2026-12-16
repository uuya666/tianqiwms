package org.jeecg.modules.wms.waybill.sf.service;

import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpEntity;
import org.apache.http.NameValuePair;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author Mr.M
 * @version 1.0
 * @description 顺丰丰桥 HTTP 请求工具类（本机最小实现，替代 SF-CSIM-EXPRESS-SDK 中的同名类）
 * @date 2025/7/14 20:32
 */
@Slf4j
public class HttpClientUtil {

    /**
     * 以表单（application/x-www-form-urlencoded）方式发送 POST 请求
     *
     * @param url    请求地址
     * @param params 表单参数
     * @return 响应报文，失败返回空字符串
     */
    public static String post(String url, Map<String, String> params) {
        List<NameValuePair> parameters = new ArrayList<>();
        if (params != null) {
            for (Map.Entry<String, String> entry : params.entrySet()) {
                parameters.add(new BasicNameValuePair(entry.getKey(), entry.getValue()));
            }
        }
        try (CloseableHttpClient httpClient = HttpClients.createDefault()) {
            HttpPost post = new HttpPost(url);
            post.setEntity(new UrlEncodedFormEntity(parameters, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = httpClient.execute(post)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode == 200) {
                    HttpEntity entity = response.getEntity();
                    return entity != null ? EntityUtils.toString(entity, StandardCharsets.UTF_8) : "";
                }
                log.error("HttpClientUtil post 请求失败, url={}, statusCode={}", url, statusCode);
            }
        } catch (Exception e) {
            log.error("HttpClientUtil post error, url=" + url, e);
        }
        return "";
    }
}
