package cn.addenda.biz.workflow.curd;

import cn.addenda.biz.workflow.entity.Workflow;
import cn.addenda.biz.workflow.mapper.WorkflowMapper;
import cn.addenda.component.base.collection.BatchUtils;
import cn.addenda.component.base.collection.IterableUtils;
import cn.addenda.component.mybatis.helper.BatchDmlHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * (Workflow)业务层
 *
 * @author addenda
 * @since 2025-08-25 14:43:23
 */
@Component
public class WorkflowCurder {

  @Autowired
  private WorkflowMapper workflowMapper;

  @Autowired
  private BatchDmlHelper batchDmlHelper;

  public int insert(Workflow workflow) {
    return workflowMapper.insert(workflow);
  }

  public int updateById(Workflow workflow) {
    return workflowMapper.updateById(workflow);
  }

  public int deleteById(Long id) {
    return workflowMapper.deleteById(id);
  }

  public void batchInsert(List<Workflow> workflowList) {
    if (workflowList == null) {
      return;
    }
    workflowList.removeIf(Objects::isNull);
    if (CollectionUtils.isEmpty(workflowList)) {
      return;
    }
    batchDmlHelper.batch(WorkflowMapper.class, workflowList,
            (mapper, workflow) -> {
              mapper.insert(workflow);
            });
  }

  public void batchUpdateById(List<Workflow> workflowList) {
    if (workflowList == null) {
      return;
    }
    workflowList.removeIf(Objects::isNull);
    if (CollectionUtils.isEmpty(workflowList)) {
      return;
    }
    batchDmlHelper.batch(WorkflowMapper.class, workflowList,
            (mapper, workflow) -> {
              mapper.updateById(workflow);
            });
  }

  public void batchDeleteById(List<Long> idList) {
    if (idList == null) {
      return;
    }
    idList.removeIf(Objects::isNull);
    if (CollectionUtils.isEmpty(idList)) {
      return;
    }
    batchDmlHelper.batch(WorkflowMapper.class, idList,
            (mapper, id) -> {
              mapper.deleteById(id);
            });
  }

  public List<Workflow> queryByEntity(Workflow workflow) {
    if (workflow == null) {
      return new ArrayList<>();
    }

    return workflowMapper.queryByEntity(workflow);
  }

  public Workflow queryById(Long id) {
    if (id == null) {
      return null;
    }
    return workflowMapper.queryById(id);
  }

  public List<Workflow> queryByIdList(List<Long> idList) {
    if (idList == null) {
      return new ArrayList<>();
    }
    idList.removeIf(Objects::isNull);
    if (CollectionUtils.isEmpty(idList)) {
      return new ArrayList<>();
    }
    return BatchUtils.applyListInBatches(idList,
            longs -> workflowMapper.queryByIdList(longs));
  }

  public Map<Long, Workflow> queryMapByEntity(Workflow workflow) {
    List<Workflow> workflowList = queryByEntity(workflow);
    return workflowList.stream().collect(Collectors.toMap(Workflow::getId, a -> a));
  }

  public Map<Long, Workflow> queryMapByIdList(List<Long> idList) {
    List<Workflow> workflowList = queryByIdList(idList);
    return workflowList.stream().collect(Collectors.toMap(Workflow::getId, a -> a));
  }

  public List<Workflow> queryByParentNode(Long parentNode) {
    Workflow param = Workflow.ofParam();
    param.setParentNode(parentNode);
    return workflowMapper.queryByEntity(param);
  }

  public void deleteByEntity(Workflow workflow) {
    workflowMapper.deleteByEntity(workflow);
  }

  public Workflow queryByDependentNode(Long dependentNode) {
    Workflow param = Workflow.ofParam();
    param.setDependentNode(dependentNode);
    return IterableUtils.oneOrNull(workflowMapper.queryByEntity(param));
  }

}
