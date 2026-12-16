package org.jeecg.modules.wms.goods.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.vo.SelectTreeModel;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.wms.goods.entity.WmsProductCategories;
import org.jeecg.modules.wms.goods.mapper.WmsProductCategoriesMapper;
import org.jeecg.modules.wms.goods.service.IWmsProductCategoriesService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @Description: 商品类别
 * @Author: jeecg-boot
 * @Date:   2026-10-31
 * @Version: V1.0
 */
@Service
public class WmsProductCategoriesServiceImpl extends ServiceImpl<WmsProductCategoriesMapper, WmsProductCategories> implements IWmsProductCategoriesService {

	/**类别编码每级的位数（一级2位，下级在上级编码后追加2位）*/
	private static final int CODE_STEP_LENGTH = 2;

	/**状态：启用*/
	private static final String STATUS_ENABLE = "1";

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void addWmsProductCategories(WmsProductCategories wmsProductCategories) {
	   //新增时设置hasChild为0
	    wmsProductCategories.setHasChild(IWmsProductCategoriesService.NOCHILD);
        //如果当前节点父ID为空则设置为根节点
		if(oConvertUtils.isEmpty(wmsProductCategories.getParentId())){
			wmsProductCategories.setParentId(IWmsProductCategoriesService.ROOT_PID_VALUE);
		}else{
			//如果当前节点父ID不为空 则设置父节点的hasChildren 为1
			WmsProductCategories parent = baseMapper.selectById(wmsProductCategories.getParentId());
			if(parent==null){
				throw new JeecgBootException("上级类别不存在");
			}
			if(!IWmsProductCategoriesService.HASCHILD.equals(parent.getHasChild())){
				parent.setHasChild(IWmsProductCategoriesService.HASCHILD);
				baseMapper.updateById(parent);
			}
		}
		//状态未指定时默认启用，避免状态为空
		if(oConvertUtils.isEmpty(wmsProductCategories.getStatus())){
			wmsProductCategories.setStatus(STATUS_ENABLE);
		}
		//类别编码由系统按层级自动生成，不使用前端传值
		wmsProductCategories.setCategoryCode(generateCategoryCode(wmsProductCategories.getParentId()));
		baseMapper.insert(wmsProductCategories);
	}
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateWmsProductCategories(WmsProductCategories wmsProductCategories) {
		WmsProductCategories entity = this.getById(wmsProductCategories.getId());
		if(entity==null) {
			throw new JeecgBootException("未找到对应实体");
		}
		String old_pid = entity.getParentId();
		String new_pid = wmsProductCategories.getParentId();
		if(oConvertUtils.isEmpty(new_pid)){
			new_pid = IWmsProductCategoriesService.ROOT_PID_VALUE;
			wmsProductCategories.setParentId(new_pid);
		}
		boolean parentChanged = !old_pid.equals(new_pid);
		if(parentChanged) {
			//上级类别不能是当前类别自身或其下级
			if(wmsProductCategories.getId().equals(new_pid) || isDescendantCategory(entity, new_pid)){
				throw new JeecgBootException("上级类别不能是当前类别或其下级类别");
			}
			if(!IWmsProductCategoriesService.ROOT_PID_VALUE.equals(new_pid)) {
				baseMapper.updateTreeNodeStatus(new_pid, IWmsProductCategoriesService.HASCHILD);
			}
		}
		//类别编码不允许直接修改
		wmsProductCategories.setCategoryCode(null);
		baseMapper.updateById(wmsProductCategories);
		if(parentChanged) {
			//上级变化后重新生成编码，并同步修改所有下级编码
			updateCategoryCode(entity, generateCategoryCode(new_pid));
			//原上级节点下已无子节点时恢复标识
			updateOldParentNode(old_pid);
		}
	}
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteWmsProductCategories(String id) throws JeecgBootException {
		//查询选中节点下所有子节点一并删除
        id = this.queryTreeChildIds(id);
        if(id.indexOf(",")>0) {
            StringBuffer sb = new StringBuffer();
            String[] idArr = id.split(",");
            for (String idVal : idArr) {
                if(idVal != null){
                    WmsProductCategories wmsProductCategories = this.getById(idVal);
                    String pidVal = wmsProductCategories.getParentId();
                    //查询此节点上一级是否还有其他子节点
                    List<WmsProductCategories> dataList = baseMapper.selectList(new QueryWrapper<WmsProductCategories>().eq("parent_id", pidVal).notIn("id",Arrays.asList(idArr)));
                    boolean flag = (dataList == null || dataList.size() == 0) && !Arrays.asList(idArr).contains(pidVal) && !sb.toString().contains(pidVal);
                    if(flag){
                        //如果当前节点原本有子节点 现在木有了，更新状态
                        sb.append(pidVal).append(",");
                    }
                }
            }
            //批量删除节点
            baseMapper.deleteBatchIds(Arrays.asList(idArr));
            //修改已无子节点的标识
            String[] pidArr = sb.toString().split(",");
            for(String pid : pidArr){
                this.updateOldParentNode(pid);
            }
        }else{
            WmsProductCategories wmsProductCategories = this.getById(id);
            if(wmsProductCategories==null) {
                throw new JeecgBootException("未找到对应实体");
            }
            //先删除节点，再判断原上级节点下是否还有子节点
            baseMapper.deleteById(id);
            updateOldParentNode(wmsProductCategories.getParentId());
        }
	}
	
	@Override
    public List<WmsProductCategories> queryTreeListNoPage(QueryWrapper<WmsProductCategories> queryWrapper) {
        List<WmsProductCategories> dataList = baseMapper.selectList(queryWrapper);
        List<WmsProductCategories> mapList = new ArrayList<>();
        for(WmsProductCategories data : dataList){
            String pidVal = data.getParentId();
            //递归查询子节点的根节点
            if(pidVal != null && !IWmsProductCategoriesService.NOCHILD.equals(pidVal)){
                WmsProductCategories rootVal = this.getTreeRoot(pidVal);
                if(rootVal != null && !mapList.contains(rootVal)){
                    mapList.add(rootVal);
                }
            }else{
                if(!mapList.contains(data)){
                    mapList.add(data);
                }
            }
        }
        return mapList;
    }

    @Override
    public List<SelectTreeModel> queryListByCode(String parentCode) {
        String pid = ROOT_PID_VALUE;
        if (oConvertUtils.isNotEmpty(parentCode)) {
            LambdaQueryWrapper<WmsProductCategories> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(WmsProductCategories::getParentId, parentCode);
            List<WmsProductCategories> list = baseMapper.selectList(queryWrapper);
            if (list == null || list.size() == 0) {
                throw new JeecgBootException("该编码【" + parentCode + "】不存在，请核实!");
            }
            if (list.size() > 1) {
                throw new JeecgBootException("该编码【" + parentCode + "】存在多个，请核实!");
            }
            pid = list.get(0).getId();
        }
        return baseMapper.queryListByPid(pid, null);
    }

    @Override
    public List<SelectTreeModel> queryListByPid(String pid) {
        if (oConvertUtils.isEmpty(pid)) {
            pid = ROOT_PID_VALUE;
        }
        return baseMapper.queryListByPid(pid, null);
    }

	/**
	 * 根据所传pid查询旧的父级节点的子节点并修改相应状态值
	 * @param pid
	 */
	private void updateOldParentNode(String pid) {
		if(oConvertUtils.isNotEmpty(pid) && !IWmsProductCategoriesService.ROOT_PID_VALUE.equals(pid)) {
			Long count = baseMapper.selectCount(new QueryWrapper<WmsProductCategories>().eq("parent_id", pid));
			if(count==null || count==0) {
				baseMapper.updateTreeNodeStatus(pid, IWmsProductCategoriesService.NOCHILD);
			}
		}
	}

	/**
	 * 生成类别编码：一级类别为2位编号（01、02、03...），下级编码为上级编码+本级2位编号（0101、010101...）
	 *
	 * @param parentId 上级类别ID，根级传空或0
	 * @return 类别编码
	 */
	private String generateCategoryCode(String parentId) {
		String prefix = "";
		List<String> parentIdList = new ArrayList<>();
		parentIdList.add(IWmsProductCategoriesService.ROOT_PID_VALUE);
		if(oConvertUtils.isNotEmpty(parentId) && !IWmsProductCategoriesService.ROOT_PID_VALUE.equals(parentId)) {
			WmsProductCategories parent = baseMapper.selectById(parentId);
			if(parent==null){
				throw new JeecgBootException("上级类别不存在");
			}
			if(oConvertUtils.isEmpty(parent.getCategoryCode())){
				throw new JeecgBootException("上级类别编码为空，请先完善上级类别数据");
			}
			prefix = parent.getCategoryCode();
			parentIdList.clear();
			parentIdList.add(parentId);
		}
		//取同级节点中最大的编码尾号，在其基础上加1
		List<WmsProductCategories> dataList = baseMapper.selectList(new LambdaQueryWrapper<WmsProductCategories>()
				.select(WmsProductCategories::getCategoryCode)
				.in(WmsProductCategories::getParentId, parentIdList));
		int maxCode = 0;
		if(dataList != null){
			for(WmsProductCategories data : dataList){
				String code = data.getCategoryCode();
				if(oConvertUtils.isEmpty(code) || !code.startsWith(prefix)){
					continue;
				}
				String subCode = code.substring(prefix.length());
				if(subCode.length()==CODE_STEP_LENGTH && subCode.matches("\\d+")){
					maxCode = Math.max(maxCode, Integer.parseInt(subCode));
				}
			}
		}
		return prefix + String.format("%0" + CODE_STEP_LENGTH + "d", maxCode + 1);
	}

	/**
	 * 修改当前节点及所有下级的编码前缀
	 *
	 * @param category 原节点（需包含旧的类别编码）
	 * @param categoryCode 新的类别编码
	 */
	private void updateCategoryCode(WmsProductCategories category, String categoryCode) {
		String oldCode = category.getCategoryCode();
		if(oConvertUtils.isEmpty(oldCode) || oConvertUtils.isEmpty(categoryCode)){
			return;
		}
		//当前节点及所有下级的编码都以旧编码开头，统一替换前缀
		List<WmsProductCategories> dataList = baseMapper.selectList(new LambdaQueryWrapper<WmsProductCategories>()
				.select(WmsProductCategories::getId, WmsProductCategories::getCategoryCode)
				.likeRight(WmsProductCategories::getCategoryCode, oldCode));
		if(dataList == null){
			return;
		}
		for(WmsProductCategories data : dataList){
			WmsProductCategories update = new WmsProductCategories();
			update.setId(data.getId());
			update.setCategoryCode(categoryCode + data.getCategoryCode().substring(oldCode.length()));
			baseMapper.updateById(update);
		}
	}

	/**
	 * 判断目标节点是否为当前节点的下级
	 *
	 * @param category 当前节点
	 * @param parentId 目标上级节点ID
	 * @return true-是下级
	 */
	private boolean isDescendantCategory(WmsProductCategories category, String parentId) {
		if(oConvertUtils.isEmpty(category.getCategoryCode())){
			return false;
		}
		WmsProductCategories parent = baseMapper.selectById(parentId);
		return parent != null && oConvertUtils.isNotEmpty(parent.getCategoryCode())
				&& parent.getCategoryCode().startsWith(category.getCategoryCode());
	}

	/**
     * 递归查询节点的根节点
     * @param pidVal
     * @return
     */
    private WmsProductCategories getTreeRoot(String pidVal){
        WmsProductCategories data =  baseMapper.selectById(pidVal);
        if(data != null && !IWmsProductCategoriesService.ROOT_PID_VALUE.equals(data.getParentId())){
            return this.getTreeRoot(data.getParentId());
        }else{
            return data;
        }
    }

    /**
     * 根据id查询所有子节点id
     * @param ids
     * @return
     */
    private String queryTreeChildIds(String ids) {
        //获取id数组
        String[] idArr = ids.split(",");
        StringBuffer sb = new StringBuffer();
        for (String pidVal : idArr) {
            if(pidVal != null){
                if(!sb.toString().contains(pidVal)){
                    if(sb.toString().length() > 0){
                        sb.append(",");
                    }
                    sb.append(pidVal);
                    this.getTreeChildIds(pidVal,sb);
                }
            }
        }
        return sb.toString();
    }

    /**
     * 递归查询所有子节点
     * @param pidVal
     * @param sb
     * @return
     */
    private StringBuffer getTreeChildIds(String pidVal,StringBuffer sb){
        List<WmsProductCategories> dataList = baseMapper.selectList(new QueryWrapper<WmsProductCategories>().eq("parent_id", pidVal));
        if(dataList != null && dataList.size()>0){
            for(WmsProductCategories tree : dataList) {
                if(!sb.toString().contains(tree.getId())){
                    sb.append(",").append(tree.getId());
                }
                this.getTreeChildIds(tree.getId(),sb);
            }
        }
        return sb;
    }

}
