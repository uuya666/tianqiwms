package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.wms.goods.entity.WmsCargoOwners;
import org.jeecg.modules.wms.goods.entity.WmsProductBrand;
import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import org.jeecg.modules.wms.goods.entity.WmsProducts;
import org.jeecg.modules.wms.goods.execl.WmsProductsImport;
import org.jeecg.modules.wms.goods.mapper.WmsProductsMapper;
import org.jeecg.modules.wms.goods.service.*;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @Description: 商品信息表
 * @Author: jeecg-boot
 * @Date:   2025-04-14
 * @Version: V1.0
 */
@Service
public class WmsProductsServiceImpl extends ServiceImpl<WmsProductsMapper, WmsProducts> implements IWmsProductsService {

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private IWmsCargoOwnersService wmsCargoOwnersService;

    @Autowired
    private IWmsProductCategoriesService wmsProductCategoriesService;

    @Autowired
    private IWmsProductImagesService wmsProductImagesService;
    @Autowired
    private IWmsProductBrandService wmsProductBrandService;


    @Transactional(rollbackFor = Exception.class)
    @Override
    public void add(WmsProducts wmsProducts) {
        //校验货主加商品编码在商品表的唯一性
        if(checkProductCode(wmsProducts)){
            throw new RuntimeException("货主加商品编码在商品表中已存在");
        }
        //生成商品条码
        wmsProducts.setProductBarcode(generateProductBarcode(wmsProducts));
        //保存商品
        save(wmsProducts);
//        String productImgs= wmsProducts.getProductImgs();
//        if(productImgs!=null){
//            //图片
//            String[] productImgArr = productImgs.split(",");
//            for (String productImg : productImgArr) {
//                WmsProductImages wmsProductImages = new WmsProductImages();
//                wmsProductImages.setProductId(wmsProducts.getId());
//                wmsProductImages.setOriginal(productImg);
//                wmsProductImagesService.save(wmsProductImages);
//            }
//        }
    }

    /**
     * 校验货主加商品编码在商品表的唯一性
     * @param wmsProducts
     * @return 不存在返回false，存在返回true
     */
    public boolean checkProductCode(WmsProducts wmsProducts) {
        String ownerId = wmsProducts.getOwnerId();
        String productCode = wmsProducts.getProductCode();
        //根据货主和商品编码查询
        List<WmsProducts> wmsProductsList = baseMapper.selectList(lambdaQuery().getWrapper()
                .eq(WmsProducts::getOwnerId,ownerId)
                .eq(WmsProducts::getProductCode,productCode));
        return wmsProductsList.size()>0;

    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void edit(WmsProducts wmsProducts) {
        String id = wmsProducts.getId();
        WmsProducts wmsProductsOld = getById(id);
        //如果商品编码有变化
        if(!wmsProductsOld.getProductCode().equals(wmsProducts.getProductCode())){
            //校验商品编码在商品表中的 uniqueness
            if(!checkProductCode(wmsProducts)){
                throw new RuntimeException("商品编码在商品表中已存在");
            }
        }
        //如果商品条码为空则生成商品条码
        if(wmsProducts.getProductBarcode().isEmpty()){
            wmsProducts.setProductBarcode(generateProductBarcode(wmsProducts));
        }
        updateById(wmsProducts);
        //如果商品图片有变化
//        String productImgsOld = wmsProductsOld.getProductImgs()==null?"":wmsProductsOld.getProductImgs();
//        String productImgsNew = wmsProducts.getProductImgs()==null?"":wmsProducts.getProductImgs();
//        if(!productImgsOld.equals(productImgsNew)){
//            LambdaQueryWrapper<WmsProductImages> queryWrapper = new LambdaQueryWrapper<WmsProductImages>().eq(WmsProductImages::getProductId, id);
//            wmsProductImagesService.remove(queryWrapper);
//            if(productImgsNew!=null){
//                //图片
//                String[] productImgArr = productImgsNew.split(",");
//                for (String productImg : productImgArr) {
//                    WmsProductImages wmsProductImages = new WmsProductImages();
//                    wmsProductImages.setProductId(wmsProducts.getId());
//                    wmsProductImages.setOriginal(productImg);
//                    wmsProductImagesService.save(wmsProductImages);
//                }
//            }
//        }
    }

    /**
     * 导入商品
     * @param wmsProductsImportList
     */
    @Override
    public void importProduct(List<WmsProductsImport> wmsProductsImportList) {
        int rowNum = 0;
        for (WmsProductsImport wmsProductsImport : wmsProductsImportList){
            rowNum++;
            WmsProducts products;
            try {
                products = convertWmsProducts(wmsProductsImport);
            } catch (RuntimeException e) {
                throw new RuntimeException("第" + rowNum + "行数据导入失败：" + e.getMessage(), e);
            }
            add(products);
        }
    }
    /**
     * 将WmsProductsImport转换为WmsProducts
     * @param wmsProductsImport
     * @return WmsProducts
     */
    private WmsProducts convertWmsProducts(WmsProductsImport wmsProductsImport) {
        WmsProducts wmsProducts = new WmsProducts();
        BeanUtils.copyProperties(wmsProductsImport,wmsProducts);
        //处理名称
        //货主名称
        String ownerName = trimName(wmsProductsImport.getOwnerName());
        //根据货主名称查询货主
        LambdaQueryWrapper<WmsCargoOwners> eq = new LambdaQueryWrapper<WmsCargoOwners>()
                .eq(WmsCargoOwners::getOwnerName, ownerName);
        WmsCargoOwners wmsCargoOwners = wmsCargoOwnersService.getOne(eq);
        if (wmsCargoOwners == null) {
            throw new RuntimeException("货主【" + ownerName + "】不存在，请先在货主管理中维护该货主");
        }
        wmsProducts.setOwnerId(wmsCargoOwners.getId());

        //根据商品分类名称查询分类
        String categoryName = trimName(wmsProductsImport.getCategoryName());
        LambdaQueryWrapper<WmsProductCategories> queryWrapper = new LambdaQueryWrapper<WmsProductCategories>()
                .eq(WmsProductCategories::getCategoryName, categoryName);
        WmsProductCategories wmsProductCategories = wmsProductCategoriesService.getOne(queryWrapper);
        if (wmsProductCategories == null) {
            throw new RuntimeException("商品分类【" + categoryName + "】不存在，请先在分类管理中维护该分类");
        }
        wmsProducts.setCategoryId(wmsProductCategories.getId());
        //根据品牌名称查询 品牌
        String brandName = trimName(wmsProductsImport.getProductBrandName());
        LambdaQueryWrapper<WmsProductBrand> queryWrapper2 = new LambdaQueryWrapper<WmsProductBrand>()
                .eq(WmsProductBrand::getName, brandName);
        WmsProductBrand wmsProductBrand = wmsProductBrandService.getOne(queryWrapper2);
        if (wmsProductBrand == null) {
            throw new RuntimeException("商品品牌【" + brandName + "】不存在，请先在品牌管理中维护该品牌");
        }
        wmsProducts.setProductBrand(wmsProductBrand.getId());

        return wmsProducts;
    }

    /**
     * 名称去首尾空格，避免Excel中多余空格导致匹配不到
     */
    private String trimName(String name) {
        return name == null ? null : name.trim();
    }



    /**
     * 生成商品条码全局唯一
     * @return
     */
    public String generateProductBarcode(WmsProducts wmsProducts) {
        //编码规则：6位货主编码+4位商品类别+6位序号
        //货主编码
        String ownerCode = wmsCargoOwnersService.getById(wmsProducts.getOwnerId()).getOwnerCode();
        //商品类型编码
        String categoryCode = wmsProductCategoriesService.getById(wmsProducts.getCategoryId()).getCategoryCode();

        String code = null;
        try {
            code = String.format("%06d", redisUtil.incr("WMS_PRO_BARCODE", 1));
        } catch (Exception e) {
            e.printStackTrace();
        }
        code = ownerCode + categoryCode + code;
        return code;
    }


}
