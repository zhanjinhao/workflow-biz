package cn.addenda.biz.workflow.manager;

import cn.addenda.biz.workflow.bo.ConvertToCountersignBo;
import cn.addenda.biz.workflow.bo.CreateWorkflowBo;
import cn.addenda.biz.workflow.bo.TransferBo;
import cn.addenda.biz.workflow.bo.WorkflowTree;
import cn.addenda.biz.workflow.curd.WorkflowCurder;
import cn.addenda.biz.workflow.entity.Workflow;
import cn.addenda.component.base.collection.ArrayUtils;
import cn.addenda.component.base.collection.IterableUtils;
import cn.addenda.component.base.exception.ServiceException;
import cn.addenda.component.base.string.Slf4jUtils;
import cn.addenda.component.transaction.PlatformTransactionHelper;
import cn.addenda.mybatisbasemodel.simple.SimpleBaseModel;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class WorkflowManager {

  @Autowired
  private PlatformTransactionHelper platformTransactionHelper;

  @Autowired
  private WorkflowCurder workflowCurder;

  public Workflow assertWorkflowCanHandle(Long id) {
    Workflow workflow = workflowCurder.queryById(id);
    if (workflow == null) {
      throw new ServiceException("无法查询到该节点");
    }
    if (!Workflow.NODE_TYPE_HANDLE.equals(workflow.getNodeType())) {
      throw new ServiceException("当前不是处理节点");
    }
    Workflow tmp = workflow;
    while (tmp != null) {
      if (!Workflow.NODE_STATE_READY.equals(tmp.getNodeState())
              && !Workflow.NODE_STATE_WAITING.equals(tmp.getNodeState())
              && !Workflow.NODE_STATE_BLOCKING.equals(tmp.getNodeState())) {
        throw new ServiceException("该节点不是待处理状态");
      }
      tmp = workflowCurder.queryById(tmp.getParentNode());
    }

    return workflow;
  }

  public Workflow assertWorkflowCanRevoke(Long id) {
    Workflow workflow = workflowCurder.queryById(id);
    if (workflow == null) {
      throw new ServiceException("无法查询到该节点");
    }
    if (!Workflow.NODE_TYPE_AND_COUNTERSIGN.equals(workflow.getNodeType())) {
      throw new ServiceException("当前不是AND_COUNTERSIGN处理节点");
    }
    if (!Workflow.NODE_STATE_BLOCKING.equals(workflow.getNodeState())) {
      throw new ServiceException("该节点不是待处理状态");
    }
    return workflow;
  }

  private Long getDependentNodeId(String dependentUuid, Map<String, Workflow> dbHandlerWorkflowMap, Set<String> usedDependentUuidSet) {
    Workflow dependentWorkflow = dbHandlerWorkflowMap.remove(dependentUuid);
    if (dependentWorkflow == null) {
      if (usedDependentUuidSet.contains(dependentUuid)) {
        throw new ServiceException("一个节点只能被依赖一次");
      } else {
        throw new ServiceException("无法查询到依赖节点");
      }
    }
    usedDependentUuidSet.add(dependentUuid);
    return dependentWorkflow.getId();
  }

  /**
   * 创建AND会签
   */
  public void createAndCountersign(List<CreateWorkflowBo> createWorkflowBoList) {
    doCreateCountersign(createWorkflowBoList, Workflow.NODE_TYPE_AND_COUNTERSIGN);
  }

  /**
   * 创建OR会签
   */
  public void createOrCountersign(List<CreateWorkflowBo> createWorkflowBoList) {
    doCreateCountersign(createWorkflowBoList, Workflow.NODE_TYPE_OR_COUNTERSIGN);
  }

  private void doCreateCountersign(List<CreateWorkflowBo> createWorkflowBoList, String nodeType) {
    validCreateWorkflowBo(createWorkflowBoList);

    platformTransactionHelper.doTransaction(() -> {
      Workflow root = createCountersignWorkflow(nodeType);
      workflowCurder.insert(root);

      // 已经入库的handler节点 & 已经被依赖过的节点
      Map<String, Workflow> dbWorkflowHandlerMap = new HashMap<>();
      Set<String> usedDependentUuidSet = new HashSet<>();

      // 先滤出来无依赖的节点，这部分先入库
      List<CreateWorkflowBo> withoutDependencyCreateWorkflowBoList =
              createWorkflowBoList.stream().filter(a -> a.getDependentUuid() == null).collect(Collectors.toList());
      if (CollectionUtils.isEmpty(withoutDependencyCreateWorkflowBoList)) {
        throw new ServiceException("至少需要一个无依赖节点");
      }
      for (CreateWorkflowBo createWorkflowBo : withoutDependencyCreateWorkflowBoList) {
        Workflow handler = toHandleWorkflow(createWorkflowBo, root.getId(), root.getGroupId());
        handler.setNodeState(Workflow.NODE_STATE_READY);
        workflowCurder.insert(handler);
        dbWorkflowHandlerMap.put(handler.getUuid(), handler);
      }

      List<String> withoutDependencyCreateWorkflowBoUuidList =
              withoutDependencyCreateWorkflowBoList.stream()
                      .map(CreateWorkflowBo::getUuid).collect(Collectors.toList());
      createWorkflowBoList.removeIf(a -> withoutDependencyCreateWorkflowBoUuidList.contains(a.getUuid()));

      // 有依赖的节点入库
      for (CreateWorkflowBo createWorkflowBo : createWorkflowBoList) {
        String uuid = createWorkflowBo.getUuid();
        String dependentUuid = createWorkflowBo.getDependentUuid();
        Workflow handler = toHandleWorkflow(createWorkflowBo, root.getId(), root.getGroupId());
        handler.setNodeState(Workflow.NODE_STATE_WAITING);
        handler.setDependentNode(getDependentNodeId(dependentUuid, dbWorkflowHandlerMap, usedDependentUuidSet));
        workflowCurder.insert(handler);
        dbWorkflowHandlerMap.put(uuid, handler);
      }
    });
  }

  private void validCreateWorkflowBo(List<CreateWorkflowBo> createWorkflowBoList) {
    for (CreateWorkflowBo createWorkflowBo : createWorkflowBoList) {
      if (createWorkflowBo.getCandidate() == null) {
        throw new ServiceException("candidate不能为空");
      }
      if (createWorkflowBo.getNodeTitle() == null) {
        throw new ServiceException("nodeTitle不能为空");
      }
      if (createWorkflowBo.getUuid() == null) {
        throw new ServiceException("uuid不能为空");
      }
      if (createWorkflowBo.getBizId() == null) {
        throw new ServiceException("bizId不能为空");
      }
    }
    if (createWorkflowBoList.stream().map(CreateWorkflowBo::getUuid).count() != createWorkflowBoList.size()) {
      throw new ServiceException("uuid不能重复");
    }
  }

  private Workflow createCountersignWorkflow(String nodeType) {
    Workflow root = new Workflow();
    root.setNodeType(nodeType);
    root.setDependentNode(null);
    root.setNodeState(Workflow.NODE_STATE_BLOCKING);
    root.setParentNode(null);
    root.setInitiationType(Workflow.INITIATION_TYPE_CREATE_COUNTERSIGN);
    root.setInitiator(SimpleBaseModel.peekUser());
    root.setInitiationDt(LocalDateTime.now());
    root.setCandidate(null);
    root.setHandler(null);
    root.setHandleTime(null);
    root.setNodeTitle(null);
    root.setNodeDescription(null);
    root.setBizId(null);
    root.setUuid(generateUuid());
    root.setGroupId(generateUuid());
    root.setSourceNodeId(null);
    return root;
  }

  private Workflow toHandleWorkflow(CreateWorkflowBo createWorkflowBo, Long parentId, String groupId) {
    Workflow handler = new Workflow();
    handler.setNodeType(Workflow.NODE_TYPE_HANDLE);
    handler.setDependentNode(null);
    handler.setNodeState(null);
    handler.setParentNode(parentId);
    handler.setInitiationType(Workflow.INITIATION_TYPE_CREATE_COUNTERSIGN);
    handler.setInitiator(SimpleBaseModel.peekUser());
    handler.setInitiationDt(LocalDateTime.now());
    handler.setCandidate(createWorkflowBo.getCandidate());
    handler.setHandler(null);
    handler.setHandleTime(null);
    handler.setNodeTitle(createWorkflowBo.getNodeTitle());
    handler.setNodeDescription(createWorkflowBo.getNodeDescription());
    handler.setBizId(createWorkflowBo.getBizId());
    handler.setUuid(createWorkflowBo.getUuid());
    handler.setGroupId(groupId);
    handler.setSourceNodeId(null);
    return handler;
  }

  /**
   * 转会签
   */
  public void convertToCountersign(ConvertToCountersignBo convertToCountersignBo) {
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList =
            convertToCountersignBo.getConvertToCountersignWorkflowBoList();
    validConvertToCountersignWorkflowBo(convertToCountersignWorkflowBoList);

    Long id = convertToCountersignBo.getId();
    Workflow workflow = assertWorkflowCanHandle(id);

    platformTransactionHelper.doTransaction(() -> {
      Workflow andCountersign = createAndCountersignWorkflow(workflow, Workflow.INITIATION_TYPE_CONVERT_TO_COUNTERSIGN);
      workflowCurder.insert(andCountersign);

      // 依赖workflow的节点 转为 依赖andCountersign
      Workflow dependentNode = workflowCurder.queryByDependentNode(workflow.getId());
      if (dependentNode != null) {
        dependentNode.setDependentNode(andCountersign.getId());
        workflowCurder.updateById(dependentNode);
      }

      // 已经入库的节点
      Map<String, Workflow> dbHandlerWorkflowMap = new HashMap<>();
      Set<String> usedDependentUuidSet = new HashSet<>();

      // 先滤出来没无依赖的节点，这部分先入库
      List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> withoutDependencyConvertToCountersignWorkflowBoList =
              convertToCountersignWorkflowBoList.stream().filter(a -> a.getDependentUuid() == null).collect(Collectors.toList());
      if (CollectionUtils.isEmpty(withoutDependencyConvertToCountersignWorkflowBoList)) {
        throw new ServiceException("至少需要一个无依赖节点");
      }
      boolean containsOriginalNode = false;
      for (ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo :
              withoutDependencyConvertToCountersignWorkflowBoList) {
        String uuid = convertToCountersignWorkflowBo.getUuid();
        if (uuid.equals(workflow.getUuid())) {
          workflow.setNodeState(Workflow.NODE_STATE_READY);
          workflow.setParentNode(andCountersign.getId());
          workflow.setDependentNode(null);
          workflowCurder.updateById(workflow);
          dbHandlerWorkflowMap.put(uuid, workflow);
          containsOriginalNode = true;
        } else {
          Workflow handler = toHandleWorkflow(convertToCountersignWorkflowBo, andCountersign.getId(), andCountersign.getGroupId());
          handler.setNodeState(Workflow.NODE_STATE_READY);
          handler.setDependentNode(null);
          workflowCurder.insert(handler);
          dbHandlerWorkflowMap.put(uuid, handler);
        }
      }

      List<String> withoutDependencyConvertToCountersignWorkflowBoUuidList =
              withoutDependencyConvertToCountersignWorkflowBoList.stream()
                      .map(ConvertToCountersignBo.ConvertToCountersignWorkflowBo::getUuid).collect(Collectors.toList());
      convertToCountersignWorkflowBoList.removeIf(a -> withoutDependencyConvertToCountersignWorkflowBoUuidList.contains(a.getUuid()));


      // 有依赖的节点入库
      for (ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo :
              convertToCountersignWorkflowBoList) {
        String uuid = convertToCountersignWorkflowBo.getUuid();
        String dependentUuid = convertToCountersignWorkflowBo.getDependentUuid();
        if (uuid.equals(workflow.getUuid())) {
          workflow.setNodeState(Workflow.NODE_STATE_WAITING);
          workflow.setParentNode(andCountersign.getId());
          workflow.setDependentNode(getDependentNodeId(dependentUuid, dbHandlerWorkflowMap, usedDependentUuidSet));
          workflowCurder.updateById(workflow);
          dbHandlerWorkflowMap.put(uuid, workflow);
          containsOriginalNode = true;
        } else {
          Workflow handler = toHandleWorkflow(convertToCountersignWorkflowBo, andCountersign.getId(), andCountersign.getGroupId());
          handler.setNodeState(Workflow.NODE_STATE_WAITING);
          handler.setDependentNode(getDependentNodeId(dependentUuid, dbHandlerWorkflowMap, usedDependentUuidSet));
          workflowCurder.insert(handler);
          dbHandlerWorkflowMap.put(uuid, handler);
        }
      }
      if (!containsOriginalNode) {
        throw new ServiceException("会签节点必须包含原节点");
      }
    });
  }

  private void validConvertToCountersignWorkflowBo(List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList) {
    for (ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo : convertToCountersignWorkflowBoList) {
      if (convertToCountersignWorkflowBo.getCandidate() == null) {
        throw new ServiceException("candidate不能为空");
      }
      if (convertToCountersignWorkflowBo.getNodeTitle() == null) {
        throw new ServiceException("nodeTitle不能为空");
      }
      if (convertToCountersignWorkflowBo.getUuid() == null) {
        throw new ServiceException("uuid不能为空");
      }
      if (convertToCountersignWorkflowBo.getBizId() == null) {
        throw new ServiceException("bizId不能为空");
      }
    }
    if (convertToCountersignWorkflowBoList.stream().map(ConvertToCountersignBo.ConvertToCountersignWorkflowBo::getUuid).distinct().count() != convertToCountersignWorkflowBoList.size()) {
      throw new ServiceException("uuid不能重复");
    }
  }

  private Workflow createAndCountersignWorkflow(Workflow handler, String initiationType) {
    Workflow root = new Workflow();
    root.setNodeType(Workflow.NODE_TYPE_AND_COUNTERSIGN);
    root.setDependentNode(handler.getDependentNode());
    root.setNodeState(Workflow.NODE_STATE_BLOCKING);
    root.setParentNode(handler.getParentNode());
    root.setInitiationType(initiationType);
    root.setInitiator(SimpleBaseModel.peekUser());
    root.setInitiationDt(LocalDateTime.now());
    root.setCandidate(null);
    root.setHandler(null);
    root.setHandleTime(null);
    root.setNodeTitle(null);
    root.setNodeDescription(null);
    root.setBizId(null);
    root.setUuid(generateUuid());
    root.setGroupId(handler.getGroupId());
    root.setSourceNodeId(handler.getId());
    return root;
  }

  private Workflow toHandleWorkflow(ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo, Long parentId, String groupId) {
    Workflow handler = new Workflow();
    handler.setNodeType(Workflow.NODE_TYPE_HANDLE);
    handler.setDependentNode(null);
    handler.setNodeState(null);
    handler.setParentNode(parentId);
    handler.setInitiationType(Workflow.INITIATION_TYPE_CONVERT_TO_COUNTERSIGN);
    handler.setInitiator(SimpleBaseModel.peekUser());
    handler.setInitiationDt(LocalDateTime.now());
    handler.setCandidate(convertToCountersignWorkflowBo.getCandidate());
    handler.setHandler(null);
    handler.setHandleTime(null);
    handler.setNodeTitle(convertToCountersignWorkflowBo.getNodeTitle());
    handler.setNodeDescription(convertToCountersignWorkflowBo.getNodeDescription());
    handler.setBizId(convertToCountersignWorkflowBo.getBizId());
    handler.setUuid(convertToCountersignWorkflowBo.getUuid());
    handler.setGroupId(groupId);
    handler.setSourceNodeId(null);
    return handler;
  }

  public Workflow revokeConvertToCountersign(Long id) {
    Workflow andCountersign = assertWorkflowCanRevoke(id);

    return platformTransactionHelper.doTransaction(() -> {
      Workflow orCountersign = createAndCountersignWorkflowForRevoke(
              andCountersign, Workflow.INITIATION_TYPE_REVOKE_CONVERT_TO_COUNTERSIGN);
      workflowCurder.insert(orCountersign);

      // 依赖 andCountersign 的节点 转为 依赖 orCountersign
      Workflow dependentNode = workflowCurder.queryByDependentNode(andCountersign.getId());
      if (dependentNode != null) {
        dependentNode.setDependentNode(orCountersign.getId());
        workflowCurder.updateById(dependentNode);
      }

      // 已经入库的节点
      List<Workflow> workflowList = workflowCurder.queryByParentNode(id);
      Workflow crownPrince = null;
      for (Workflow workflow : workflowList) {
        if (Objects.equals(workflow.getId(), andCountersign.getSourceNodeId())) {
          crownPrince = workflow;
        }

        if (Workflow.NODE_STATE_READY.equals(workflow.getNodeState())
                || Workflow.NODE_STATE_WAITING.equals(workflow.getNodeState())) {
          workflow.setNodeState(Workflow.NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT);
          // 这里更新的节点，后续不会再被处理了
          workflowCurder.updateById(workflow);
        }
      }

      if (crownPrince == null) {
        throw new ServiceException("找不到转会签之前的节点");
      }

      andCountersign.setNodeState(Workflow.NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT);
      andCountersign.setDependentNode(null);
      andCountersign.setParentNode(orCountersign.getId());
      workflowCurder.updateById(andCountersign);

      Workflow workflow = cloneWorkflow(
              crownPrince, orCountersign.getId(), Workflow.INITIATION_TYPE_REVOKE_CONVERT_TO_COUNTERSIGN);
      workflowCurder.insert(workflow);

      return workflow;
    });
  }


  private Workflow cloneWorkflow(Workflow workflow, Long parentId, String initiationType) {
    Workflow handler = new Workflow();
    handler.setNodeType(Workflow.NODE_TYPE_HANDLE);
    handler.setDependentNode(null);
    handler.setNodeState(Workflow.NODE_STATE_READY);
    handler.setParentNode(parentId);
    handler.setInitiationType(initiationType);
    handler.setInitiator(SimpleBaseModel.peekUser());
    handler.setInitiationDt(LocalDateTime.now());
    handler.setCandidate(workflow.getCandidate());
    handler.setHandler(workflow.getHandler());
    handler.setHandleTime(workflow.getHandleTime());
    handler.setNodeTitle(workflow.getNodeTitle());
    handler.setNodeDescription(workflow.getNodeDescription());
    handler.setBizId(workflow.getBizId());
    handler.setUuid(generateUuid());
    handler.setGroupId(workflow.getGroupId());
    handler.setSourceNodeId(null);
    return handler;
  }


  private Workflow createAndCountersignWorkflowForRevoke(Workflow handler, String initiationType) {
    Workflow root = new Workflow();
    root.setNodeType(Workflow.NODE_TYPE_OR_COUNTERSIGN);
    root.setDependentNode(handler.getDependentNode());
    root.setNodeState(Workflow.NODE_STATE_BLOCKING);
    root.setParentNode(handler.getParentNode());
    root.setInitiationType(initiationType);
    root.setInitiator(SimpleBaseModel.peekUser());
    root.setInitiationDt(LocalDateTime.now());
    root.setCandidate(null);
    root.setHandler(null);
    root.setHandleTime(null);
    root.setNodeTitle(null);
    root.setNodeDescription(null);
    root.setBizId(null);
    root.setUuid(generateUuid());
    root.setGroupId(handler.getGroupId());
    root.setSourceNodeId(handler.getId());
    return root;
  }


  /**
   * 转交
   */
  public void transfer(TransferBo transferBo) {
    TransferBo.TransferWorkflowBo transferWorkflowBo = transferBo.getTransferWorkflowBo();
    validTransferWorkflowBo(transferWorkflowBo);

    Long id = transferBo.getId();
    Workflow workflow = assertWorkflowCanHandle(id);

    platformTransactionHelper.doTransaction(() -> {
      Workflow andCountersign = createAndCountersignWorkflow(workflow, Workflow.INITIATION_TYPE_TRANSFER);
      workflowCurder.insert(andCountersign);

      // 依赖workflow的节点 转为 依赖andCountersign
      Workflow dependentNode = workflowCurder.queryByDependentNode(workflow.getId());
      if (dependentNode != null) {
        dependentNode.setDependentNode(andCountersign.getId());
        workflowCurder.updateById(dependentNode);
      }

      workflow.setNodeState(Workflow.NODE_STATE_PASS);
      workflow.setParentNode(andCountersign.getId());
      workflow.setDependentNode(null);
      workflowCurder.updateById(workflow);

      Workflow handleWorkflow = toHandleWorkflow(transferWorkflowBo, andCountersign.getId(), andCountersign.getGroupId());
      handleWorkflow.setNodeState(Workflow.NODE_STATE_WAITING);
      handleWorkflow.setDependentNode(workflow.getId());
      workflowCurder.insert(handleWorkflow);
    });
  }

  private void validTransferWorkflowBo(TransferBo.TransferWorkflowBo transferWorkflowBo) {
    if (transferWorkflowBo.getCandidate() == null) {
      throw new ServiceException("candidate不能为空");
    }
    if (transferWorkflowBo.getNodeTitle() == null) {
      throw new ServiceException("nodeTitle不能为空");
    }
    if (transferWorkflowBo.getUuid() == null) {
      throw new ServiceException("uuid不能为空");
    }
    if (transferWorkflowBo.getBizId() == null) {
      throw new ServiceException("bizId不能为空");
    }
  }

  private Workflow toHandleWorkflow(TransferBo.TransferWorkflowBo transferWorkflowBo, Long parentId, String groupId) {
    Workflow handler = new Workflow();
    handler.setNodeType(Workflow.NODE_TYPE_HANDLE);
    handler.setDependentNode(null);
    handler.setNodeState(null);
    handler.setParentNode(parentId);
    handler.setInitiationType(Workflow.INITIATION_TYPE_TRANSFER);
    handler.setInitiator(SimpleBaseModel.peekUser());
    handler.setInitiationDt(LocalDateTime.now());
    handler.setCandidate(transferWorkflowBo.getCandidate());
    handler.setHandler(null);
    handler.setHandleTime(null);
    handler.setNodeTitle(transferWorkflowBo.getNodeTitle());
    handler.setNodeDescription(transferWorkflowBo.getNodeDescription());
    handler.setBizId(transferWorkflowBo.getBizId());
    handler.setUuid(transferWorkflowBo.getUuid());
    handler.setGroupId(groupId);
    handler.setSourceNodeId(null);
    return handler;
  }


  public Workflow revokeTransfer(Long id) {
    Workflow andCountersign = assertWorkflowCanRevoke(id);

    return platformTransactionHelper.doTransaction(() -> {
      Workflow orCountersign = createAndCountersignWorkflowForRevoke(
              andCountersign, Workflow.INITIATION_TYPE_REVOKE_TRANSFER);
      workflowCurder.insert(orCountersign);

      // 依赖 andCountersign 的节点 转为 依赖 orCountersign
      Workflow dependentNode = workflowCurder.queryByDependentNode(andCountersign.getId());
      if (dependentNode != null) {
        dependentNode.setDependentNode(orCountersign.getId());
        workflowCurder.updateById(dependentNode);
      }

      // 已经入库的节点
      List<Workflow> workflowList = workflowCurder.queryByParentNode(id);
      Workflow crownPrince = null;
      for (Workflow workflow : workflowList) {
        if (Objects.equals(workflow.getId(), andCountersign.getSourceNodeId())) {
          crownPrince = workflow;
        }

        if (Workflow.NODE_STATE_READY.equals(workflow.getNodeState())
                || Workflow.NODE_STATE_WAITING.equals(workflow.getNodeState())) {
          workflow.setNodeState(Workflow.NODE_STATE_REVOKE_TRANSFER_REJECT);
          // 这里更新的节点，后续不会再被处理了
          workflowCurder.updateById(workflow);
        }
      }

      if (crownPrince == null) {
        throw new ServiceException("找不到转会签之前的节点");
      }

      andCountersign.setNodeState(Workflow.NODE_STATE_REVOKE_TRANSFER_REJECT);
      andCountersign.setDependentNode(null);
      andCountersign.setParentNode(orCountersign.getId());
      workflowCurder.updateById(andCountersign);

      Workflow workflow = cloneWorkflow(
              crownPrince, orCountersign.getId(), Workflow.INITIATION_TYPE_REVOKE_TRANSFER);
      workflowCurder.insert(workflow);

      return workflow;
    });
  }


  private void validDependentNodeHasHandled(Workflow workflow) {
    List<Workflow> workflowList = new ArrayList<>();
    Workflow parent = workflow;
    do {
      workflowList.add(parent);
      Long parentNode = parent.getParentNode();
      parent = workflowCurder.queryById(parentNode);
    } while (parent != null);

    List<Long> dependentWorkflowIdList = workflowList.stream()
            .map(Workflow::getDependentNode).collect(Collectors.toList());
    List<Workflow> dependentWorkflowList = workflowCurder.queryByIdList(dependentWorkflowIdList);
    for (Workflow dependentWorkflow : dependentWorkflowList) {
      if (Workflow.NODE_STATE_READY.equals(dependentWorkflow.getNodeState())
              || Workflow.NODE_STATE_WAITING.equals(dependentWorkflow.getNodeState())
              || Workflow.NODE_STATE_BLOCKING.equals(dependentWorkflow.getNodeState())) {
        throw new ServiceException("依赖的节点未通过");
      }
    }
  }

  public void pass(Long id) {
    Workflow workflow = assertWorkflowCanHandle(id);

    validDependentNodeHasHandled(workflow);

    platformTransactionHelper.doTransaction(() -> {
      workflow.setNodeState(Workflow.NODE_STATE_PASS);
      workflow.setHandler(SimpleBaseModel.peekUser());
      workflow.setHandleTime(LocalDateTime.now());
      workflowCurder.updateById(workflow);

      triggerPassParentWorkflow(workflow);

      triggerReadyWorkflow(workflow);
    });
  }

  private void triggerPassParentWorkflow(Workflow workflow) {
    Long parentNode = workflow.getParentNode();
    // 递归
    while (parentNode != null) {
      Workflow parentWorkflow = workflowCurder.queryById(parentNode);
      // AND_COUNTERSIGN：兄弟节点全部通过时 -> 父节点通过
      if (Workflow.NODE_TYPE_AND_COUNTERSIGN.equals(parentWorkflow.getNodeType())) {
        List<Workflow> workflowList = workflowCurder.queryByParentNode(parentNode);
        boolean allPass = workflowList.stream().allMatch(a -> Workflow.NODE_STATE_PASS.equals(a.getNodeState()));
        if (allPass) {
          parentWorkflow.setNodeState(Workflow.NODE_STATE_PASS);
          workflowCurder.updateById(parentWorkflow);
        }
      }
      // OR_COUNTERSIGN：任意一个节点通过时 -> 父节点通过 & 未处理的兄弟节点全部跳过
      else if (Workflow.NODE_TYPE_OR_COUNTERSIGN.equals(parentWorkflow.getNodeType())) {
        parentWorkflow.setNodeState(Workflow.NODE_STATE_PASS);
        workflowCurder.updateById(parentWorkflow);

        List<Workflow> workflowList = workflowCurder.queryByParentNode(parentNode);
        Queue<Workflow> queue = new ArrayDeque<>();
        for (Workflow broWorkflow : workflowList) {
          queue.offer(broWorkflow);
        }
        while (!queue.isEmpty()) {
          Workflow poll = queue.poll();
          if (Workflow.NODE_STATE_READY.equals(poll.getNodeState())
                  || Workflow.NODE_STATE_WAITING.equals(poll.getNodeState())) {
            poll.setNodeState(Workflow.NODE_STATE_OR_SKIP);
            workflowCurder.updateById(poll);
          }
          workflowList = workflowCurder.queryByParentNode(poll.getId());
          for (Workflow broWorkflow : workflowList) {
            queue.offer(broWorkflow);
          }
        }
      } else {
        throw new ServiceException("父节点的类型只能是AND_COUNTERSIGN或OR_COUNTERSIGN");
      }
      parentNode = parentWorkflow.getParentNode();
    }
  }

  private void triggerReadyWorkflow(Workflow workflow) {
    Workflow dependentNode = workflowCurder.queryByDependentNode(workflow.getId());
    if (dependentNode == null) {
      return;
    }
    if (Workflow.NODE_STATE_WAITING.equals(dependentNode.getNodeState())) {
      dependentNode.setNodeState(Workflow.NODE_STATE_READY);
      workflowCurder.updateById(dependentNode);
    }
  }

  public void reject(Long id) {
    Workflow workflow = assertWorkflowCanHandle(id);

    validDependentNodeHasHandled(workflow);

    platformTransactionHelper.doTransaction(() -> {
      workflow.setNodeState(Workflow.NODE_STATE_REJECT);
      workflow.setHandler(SimpleBaseModel.peekUser());
      workflow.setHandleTime(LocalDateTime.now());
      workflowCurder.updateById(workflow);

      triggerRejectParentWorkflow(workflow);
    });
  }

  private void triggerRejectParentWorkflow(Workflow workflow) {
    Long parentNode = workflow.getParentNode();
    // 递归
    while (parentNode != null) {
      Workflow parentWorkflow = workflowCurder.queryById(parentNode);
      // AND_COUNTERSIGN：父节点驳回 & 未处理的兄弟节点全部跳过
      if (Workflow.NODE_TYPE_AND_COUNTERSIGN.equals(parentWorkflow.getNodeType())) {
        parentWorkflow.setNodeState(Workflow.NODE_STATE_REJECT);
        workflowCurder.updateById(parentWorkflow);

        List<Workflow> workflowList = workflowCurder.queryByParentNode(parentNode);
        Queue<Workflow> queue = new ArrayDeque<>();
        for (Workflow broWorkflow : workflowList) {
          queue.offer(broWorkflow);
        }
        while (!queue.isEmpty()) {
          Workflow poll = queue.poll();
          if (Workflow.NODE_STATE_READY.equals(poll.getNodeState())
                  || Workflow.NODE_STATE_WAITING.equals(poll.getNodeState())) {
            poll.setNodeState(Workflow.NODE_STATE_AND_SKIP);
            workflowCurder.updateById(poll);
          }
          workflowList = workflowCurder.queryByParentNode(poll.getId());
          for (Workflow broWorkflow : workflowList) {
            queue.offer(broWorkflow);
          }
        }
      }
      // OR_COUNTERSIGN：兄弟节点全部驳回时，父节点驳回
      else if (Workflow.NODE_TYPE_OR_COUNTERSIGN.equals(parentWorkflow.getNodeType())) {
        List<Workflow> workflowList = workflowCurder.queryByParentNode(parentNode);
        boolean allReject = workflowList.stream().
                allMatch(a -> ArrayUtils.asArrayList(Workflow.NODE_STATE_REJECT, Workflow.NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, Workflow.NODE_STATE_REVOKE_TRANSFER_REJECT).contains(a.getNodeState()));
        if (allReject) {
          parentWorkflow.setNodeState(Workflow.NODE_STATE_REJECT);
          workflowCurder.updateById(parentWorkflow);
        }
      } else {
        throw new ServiceException("父节点的类型只能是AND_COUNTERSIGN或OR_COUNTERSIGN");
      }
      parentNode = parentWorkflow.getParentNode();
    }
  }

  private String generateUuid() {
    return UUID.randomUUID().toString().replace("-", "");
  }

  public Workflow queryById(long id) {
    return workflowCurder.queryById(id);
  }

  public Workflow queryByUuid(String uuid) {
    Workflow param = Workflow.ofParam();
    param.setUuid(uuid);
    return IterableUtils.oneOrNull(workflowCurder.queryByEntity(param));
  }

  public Workflow queryBySourceNodeId(Long sourceNodeId) {
    Workflow param = Workflow.ofParam();
    param.setSourceNodeId(sourceNodeId);
    return IterableUtils.oneOrNull(workflowCurder.queryByEntity(param));
  }

  public WorkflowTree queryWorkflowTree(String groupId) {
    Workflow param = Workflow.ofParam();
    param.setGroupId(groupId);
    List<Workflow> workflowList = workflowCurder.queryByEntity(param);
    workflowList.sort(Comparator.comparing(Workflow::getId));

    Workflow root = IterableUtils.oneOrNull(workflowList.stream().filter(a -> a.getParentNode() == null).collect(Collectors.toList()));
    workflowList.removeIf(a -> Objects.equals(a.getId(), root.getId()));
    Map<Long, List<Workflow>> groupByParentNode = IterableUtils.toGroup(workflowList, Workflow::getParentNode);

    Queue<WorkflowTree> queue = new ArrayDeque<>();
    WorkflowTree tree = new WorkflowTree();
    BeanUtils.copyProperties(root, tree);
    queue.offer(tree);

    while (!queue.isEmpty()) {
      WorkflowTree parent = queue.poll();
      List<Workflow> workflowListSubList = groupByParentNode.get(parent.getId());
      if (CollectionUtils.isEmpty(workflowListSubList)) {
        continue;
      }

      List<Workflow> tempChildren = new ArrayList<>();
      Queue<Workflow> subQueue = new ArrayDeque<>();
      Iterator<Workflow> iterator = workflowListSubList.iterator();
      while (iterator.hasNext()) {
        Workflow next = iterator.next();
        if (next.getDependentNode() == null) {
          subQueue.offer(next);
          iterator.remove();
        }
      }

      if (subQueue.isEmpty()) {
        throw new ServiceException(
                Slf4jUtils.format("流程[{}]数据异常。必须有无依赖节点：{}。",
                        groupId, IterableUtils.collectToList(workflowListSubList, Workflow::getId)));
      }

      Map<Long, Workflow> workflowListSubMap = IterableUtils.toMap(workflowListSubList, Workflow::getDependentNode);
      while (!subQueue.isEmpty()) {
        Workflow poll = subQueue.poll();
        tempChildren.add(poll);

        do {
          poll = workflowListSubMap.remove(poll.getId());
          if (poll != null) {
            tempChildren.add(poll);
          }
        } while (poll != null);
      }

      if (!workflowListSubMap.isEmpty()) {
        throw new ServiceException(Slf4jUtils.format("流程[{}]数据异常。依赖节点不存在：{}。",
                groupId, IterableUtils.collectToList(workflowListSubMap.values(), Workflow::getId)));
      }

      for (Workflow workflow : tempChildren) {
        WorkflowTree child = new WorkflowTree();
        BeanUtils.copyProperties(workflow, child);
        parent.getChildren().add(child);
        queue.offer(child);
      }
    }

    return tree;
  }

  public void deleteAll() {
    workflowCurder.deleteByEntity(Workflow.ofParam());
  }

  public List<Workflow> queryByParentNode(Long parentNode) {
    return workflowCurder.queryByParentNode(parentNode);
  }

  public Workflow queryByDependentNode(Long dependentNode) {
    return workflowCurder.queryByDependentNode(dependentNode);
  }

}
