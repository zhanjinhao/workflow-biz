package cn.addenda.biz.workflow.test;

import cn.addenda.biz.workflow.WorkflowApplication;
import cn.addenda.biz.workflow.bo.*;
import cn.addenda.biz.workflow.entity.Workflow;
import cn.addenda.biz.workflow.manager.WorkflowManager;
import cn.addenda.component.base.collection.ArrayUtils;
import cn.addenda.component.base.exception.ServiceException;
import cn.addenda.component.base.jackson.util.JacksonUtils;
import cn.addenda.mybatisbasemodel.simple.SimpleBaseModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static cn.addenda.biz.workflow.bo.TreeSkeletonBo.of;
import static cn.addenda.biz.workflow.entity.Workflow.*;

@SpringBootTest(classes = WorkflowApplication.class)
class WorkflowManagerTest {

  @Autowired
  private WorkflowManager workflowManager;

  @BeforeEach
  void beforeEach() {
    SimpleBaseModel.pushUser("addenda");
    workflowManager.deleteAll();
  }

  private CreateWorkflowBo createCreateWorkflowBo(String candidate, String bizId, String dependentUuid) {
    CreateWorkflowBo createWorkflowBo = new CreateWorkflowBo();
    createWorkflowBo.setCandidate(candidate);
    createWorkflowBo.setNodeTitle(candidate + "-待处理任务");
    createWorkflowBo.setNodeDescription(candidate + "-待处理任务");
    createWorkflowBo.setBizId(bizId);
    createWorkflowBo.setUuid(generateUuid());
    createWorkflowBo.setDependentUuid(dependentUuid);
    return createWorkflowBo;
  }

  private ConvertToCountersignBo.ConvertToCountersignWorkflowBo createConvertToCountersignWorkflowBo(
          Workflow workflow, String dependentUuid) {
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo =
            new ConvertToCountersignBo.ConvertToCountersignWorkflowBo();
    convertToCountersignWorkflowBo.setCandidate(workflow.getCandidate());
    convertToCountersignWorkflowBo.setNodeTitle(workflow.getNodeTitle());
    convertToCountersignWorkflowBo.setNodeDescription(workflow.getNodeDescription());
    convertToCountersignWorkflowBo.setBizId(workflow.getBizId());
    convertToCountersignWorkflowBo.setUuid(workflow.getUuid());
    convertToCountersignWorkflowBo.setDependentUuid(dependentUuid);
    return convertToCountersignWorkflowBo;
  }

  private ConvertToCountersignBo.ConvertToCountersignWorkflowBo createConvertToCountersignWorkflowBo(
          String candidate, String bizId, String dependentUuid) {
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convertToCountersignWorkflowBo =
            new ConvertToCountersignBo.ConvertToCountersignWorkflowBo();
    convertToCountersignWorkflowBo.setCandidate(candidate);
    convertToCountersignWorkflowBo.setNodeTitle(candidate + "-待处理任务");
    convertToCountersignWorkflowBo.setNodeDescription(candidate + "-待处理任务");
    convertToCountersignWorkflowBo.setBizId(bizId);
    convertToCountersignWorkflowBo.setUuid(generateUuid());
    convertToCountersignWorkflowBo.setDependentUuid(dependentUuid);
    return convertToCountersignWorkflowBo;
  }

  private TransferBo.TransferWorkflowBo createTransferWorkflowBo(String candidate, String bizId) {
    TransferBo.TransferWorkflowBo transferWorkflowBo = new TransferBo.TransferWorkflowBo();
    transferWorkflowBo.setCandidate(candidate);
    transferWorkflowBo.setNodeTitle(candidate + "-待处理任务");
    transferWorkflowBo.setNodeDescription(candidate + "-待处理任务");
    transferWorkflowBo.setBizId(bizId);
    transferWorkflowBo.setUuid(generateUuid());
    return transferWorkflowBo;
  }

  @Test
  void testCreateOrCountersign() {
//    doTestCreateOrCountersign();
  }

  private Workflow doTestCreateOrCountersign() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    CreateWorkflowBo create_c = createCreateWorkflowBo("c", "1", create_b.getUuid());
    workflowManager.createOrCountersign(ArrayUtils.asArrayList(create_a, create_b, create_c));

    Workflow a = workflowManager.queryByUuid(create_a.getUuid());
    Workflow c = workflowManager.queryByUuid(create_c.getUuid());

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    ConvertToCountersignBo convertToCountersignBo1 = new ConvertToCountersignBo();
    convertToCountersignBo1.setId(b1.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList1 = new ArrayList<>();
    convertToCountersignBo1.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList1);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_b = createConvertToCountersignWorkflowBo(b1, null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_c = createConvertToCountersignWorkflowBo("c", "1", convert1_b.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_d = createConvertToCountersignWorkflowBo("d", "1", null);
    convertToCountersignWorkflowBoList1.add(convert1_b);
    convertToCountersignWorkflowBoList1.add(convert1_c);
    convertToCountersignWorkflowBoList1.add(convert1_d);

    workflowManager.convertToCountersign(convertToCountersignBo1);

    // --------------------------------------------------------------------------------

    Workflow revoke_b1 = workflowManager.queryBySourceNodeId(b1.getId());
    Workflow revoke_b1_result = workflowManager.revokeConvertToCountersign(revoke_b1.getId());

    // --------------------------------------------------------------------------------

    Workflow b2 = workflowManager.queryByUuid(revoke_b1_result.getUuid());

    ConvertToCountersignBo convertToCountersignBo2 = new ConvertToCountersignBo();
    convertToCountersignBo2.setId(b2.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList2 = new ArrayList<>();
    convertToCountersignBo2.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList2);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_c = createConvertToCountersignWorkflowBo("c", "1", null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_b = createConvertToCountersignWorkflowBo(revoke_b1_result, convert2_c.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_d = createConvertToCountersignWorkflowBo("d", "1", convert2_b.getUuid());
    convertToCountersignWorkflowBoList2.add(convert2_b);
    convertToCountersignWorkflowBoList2.add(convert2_c);
    convertToCountersignWorkflowBoList2.add(convert2_d);

    workflowManager.convertToCountersign(convertToCountersignBo2);

    // --------------------------------------------------------------------------------

    Workflow revoke_b2 = workflowManager.queryBySourceNodeId(b2.getId());
    Workflow revoke_b2_result = workflowManager.revokeConvertToCountersign(revoke_b2.getId());

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(b2.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));

    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),

            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_WAITING, null),

            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),

            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "b"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),

            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "c"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "b")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),

            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),

            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),

            of(NODE_TYPE_HANDLE, "c", NODE_STATE_WAITING, null)

    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_b2_result;
  }

  @Test
  void testCreateOrCountersignPass() {
    Workflow b = doTestCreateOrCountersign();

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.pass(aId);
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "该节点不是待处理状态");
    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_OR_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testCreateOrCountersignReject() {
    Workflow b = doTestCreateOrCountersign();

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();

    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.reject(finalB.getId());
      }
    }, "依赖的节点未通过");

    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    List<Workflow> workflowList = workflowManager.queryByParentNode(parent.getId());
    workflowList.removeIf(i -> Objects.equals(aId, i.getId()));
    workflowList.removeIf(i -> Objects.equals(finalB.getId(), i.getId()));
    Workflow c = workflowList.get(0);

    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.reject(finalC.getId());
      }
    }, "依赖的节点未通过");

    workflowManager.reject(aId);
    workflowManager.reject(b.getId());

    workflowManager.reject(c.getId());
    a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    c = workflowManager.queryById(c.getId());
    parent = workflowManager.queryById(parent.getId());
    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testTransferDependent2() {
//    doTestTransferDependent2();
  }

  private Workflow doTestTransferDependent2() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "2", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "2", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // ------------------------------------------------------------------------------------------

    Workflow a1 = workflowManager.queryByUuid(create_a.getUuid());

    TransferBo transferBo1 = new TransferBo();
    transferBo1.setId(a1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo1 = createTransferWorkflowBo("d", "2");
    transferBo1.setTransferWorkflowBo(transferWorkflowBo1);
    workflowManager.transfer(transferBo1);

    // ------------------------------------------------------------------------------------------

    Workflow revoke_a1 = workflowManager.queryBySourceNodeId(a1.getId());
    Workflow revoke_a1_result = workflowManager.revokeTransfer(revoke_a1.getId());

    // ------------------------------------------------------------------------------------------

    Workflow a2 = workflowManager.queryByUuid(revoke_a1_result.getUuid());
    TransferBo transferBo2 = new TransferBo();
    transferBo2.setId(a2.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo2 = createTransferWorkflowBo("d", "2");
    transferBo2.setTransferWorkflowBo(transferWorkflowBo2);
    workflowManager.transfer(transferBo2);

    // ------------------------------------------------------------------------------------------

    Workflow revoke_a2 = workflowManager.queryBySourceNodeId(a2.getId());
    Workflow revoke_a2_result = workflowManager.revokeTransfer(revoke_a2.getId());

    // ------------------------------------------------------------------------------------------

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(a2.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));

    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_WAITING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, "a"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, "a")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_WAITING, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_a2_result;
  }

  @Test
  void testTransferDependent2Pass() {
    Workflow a = doTestTransferDependent2();
    Workflow workflow = workflowManager.queryById(workflowManager.queryById(a.getParentNode()).getParentNode());
    Workflow b = workflowManager.queryByDependentNode(workflow.getId());

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = a.getId();
    workflowManager.pass(aId);
    workflowManager.pass(b.getId());
    a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testTransferDependent2Reject() {
    Workflow a = doTestTransferDependent2();
    Workflow workflow = workflowManager.queryById(workflowManager.queryById(a.getParentNode()).getParentNode());
    Workflow b = workflowManager.queryByDependentNode(workflow.getId());

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.reject(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = a.getId();
    workflowManager.reject(aId);
    a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testConvertToCountersign1() {
//    doTestConvertToCountersign1();
  }

  private Workflow doTestConvertToCountersign1() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // --------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    ConvertToCountersignBo convertToCountersignBo1 = new ConvertToCountersignBo();
    convertToCountersignBo1.setId(b1.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList1 = new ArrayList<>();
    convertToCountersignBo1.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList1);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_b = createConvertToCountersignWorkflowBo(b1, null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_c = createConvertToCountersignWorkflowBo("c", "1", convert1_b.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_d = createConvertToCountersignWorkflowBo("d", "1", null);
    convertToCountersignWorkflowBoList1.add(convert1_b);
    convertToCountersignWorkflowBoList1.add(convert1_c);
    convertToCountersignWorkflowBoList1.add(convert1_d);

    workflowManager.convertToCountersign(convertToCountersignBo1);

    // --------------------------------------------------------------------------------

    Workflow revoke_b1 = workflowManager.queryBySourceNodeId(b1.getId());
    Workflow revoke_b1_result = workflowManager.revokeConvertToCountersign(revoke_b1.getId());

    // --------------------------------------------------------------------------------

    Workflow b2 = workflowManager.queryByUuid(revoke_b1_result.getUuid());

    ConvertToCountersignBo convertToCountersignBo2 = new ConvertToCountersignBo();
    convertToCountersignBo2.setId(b2.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList2 = new ArrayList<>();
    convertToCountersignBo2.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList2);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_c = createConvertToCountersignWorkflowBo("c", "1", null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_b = createConvertToCountersignWorkflowBo(revoke_b1_result, convert2_c.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_d = createConvertToCountersignWorkflowBo("d", "1", convert2_b.getUuid());
    convertToCountersignWorkflowBoList2.add(convert2_b);
    convertToCountersignWorkflowBoList2.add(convert2_c);
    convertToCountersignWorkflowBoList2.add(convert2_d);

    workflowManager.convertToCountersign(convertToCountersignBo2);

    // --------------------------------------------------------------------------------

    Workflow b3 = workflowManager.queryByUuid(revoke_b1_result.getUuid());
    Workflow revoke_b2 = workflowManager.queryBySourceNodeId(b3.getId());
    Workflow revoke_b2_result = workflowManager.revokeConvertToCountersign(revoke_b2.getId());

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(b3.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));

    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "b"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "c"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "b")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_b2_result;
  }

  @Test
  void testConvertToCountersign2() {
//    doTestConvertToCountersign2();
  }

  private Workflow doTestConvertToCountersign2() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // --------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    ConvertToCountersignBo convertToCountersignBo1 = new ConvertToCountersignBo();
    convertToCountersignBo1.setId(b1.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList1 = new ArrayList<>();
    convertToCountersignBo1.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList1);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_b = createConvertToCountersignWorkflowBo(b1, null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_c = createConvertToCountersignWorkflowBo("c", "1", convert1_b.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_d = createConvertToCountersignWorkflowBo("d", "1", null);
    convertToCountersignWorkflowBoList1.add(convert1_b);
    convertToCountersignWorkflowBoList1.add(convert1_c);
    convertToCountersignWorkflowBoList1.add(convert1_d);

    workflowManager.convertToCountersign(convertToCountersignBo1);

    // --------------------------------------------------------------------------------

    Workflow c1 = workflowManager.queryByUuid(convert1_c.getUuid());

    ConvertToCountersignBo convertToCountersignBo2 = new ConvertToCountersignBo();
    convertToCountersignBo2.setId(c1.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList2 = new ArrayList<>();
    convertToCountersignBo2.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList2);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_e = createConvertToCountersignWorkflowBo("e", "1", null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_c = createConvertToCountersignWorkflowBo(c1, convert2_e.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert2_f = createConvertToCountersignWorkflowBo("f", "1", null);
    convertToCountersignWorkflowBoList2.add(convert2_e);
    convertToCountersignWorkflowBoList2.add(convert2_c);
    convertToCountersignWorkflowBoList2.add(convert2_f);

    workflowManager.convertToCountersign(convertToCountersignBo2);

    // --------------------------------------------------------------------------------

    Workflow revoke_c1 = workflowManager.queryBySourceNodeId(c1.getId());
    Workflow revoke_c1_result = workflowManager.revokeConvertToCountersign(revoke_c1.getId());

    // --------------------------------------------------------------------------------

    Workflow b3 = workflowManager.queryByUuid(revoke_c1_result.getUuid());

    ConvertToCountersignBo convertToCountersignBo3 = new ConvertToCountersignBo();
    convertToCountersignBo3.setId(b3.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList3 = new ArrayList<>();
    convertToCountersignBo3.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList3);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert3_c = createConvertToCountersignWorkflowBo(revoke_c1_result, null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert3_e = createConvertToCountersignWorkflowBo("e", "1", convert3_c.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert3_f = createConvertToCountersignWorkflowBo("f", "1", convert3_e.getUuid());
    convertToCountersignWorkflowBoList3.add(convert3_e);
    convertToCountersignWorkflowBoList3.add(convert3_c);
    convertToCountersignWorkflowBoList3.add(convert3_f);

    workflowManager.convertToCountersign(convertToCountersignBo3);

    // --------------------------------------------------------------------------------

    Workflow c2 = workflowManager.queryByUuid(revoke_c1_result.getUuid());
    Workflow revoke_c2 = workflowManager.queryBySourceNodeId(c2.getId());
    Workflow revoke_c2_result = workflowManager.revokeConvertToCountersign(revoke_c2.getId());

    // --------------------------------------------------------------------------------

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(c2.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));

    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "b"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "e"),
            of(NODE_TYPE_HANDLE, "f", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "c"),
            of(NODE_TYPE_HANDLE, "f", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "e")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "f", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "f", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_c2_result;
  }

  @Test
  void testConvertToCountersign3() {
//    doTestConvertToCountersign3();
  }

  private Workflow doTestConvertToCountersign3() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // --------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    ConvertToCountersignBo convertToCountersignBo1 = new ConvertToCountersignBo();
    convertToCountersignBo1.setId(b1.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList1 = new ArrayList<>();
    convertToCountersignBo1.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList1);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_b = createConvertToCountersignWorkflowBo(b1, null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_c = createConvertToCountersignWorkflowBo("c", "1", convert1_b.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_d = createConvertToCountersignWorkflowBo("d", "1", null);
    convertToCountersignWorkflowBoList1.add(convert1_b);
    convertToCountersignWorkflowBoList1.add(convert1_c);
    convertToCountersignWorkflowBoList1.add(convert1_d);

    workflowManager.convertToCountersign(convertToCountersignBo1);

    // --------------------------------------------------------------------------------

    Workflow c1 = workflowManager.queryByUuid(convert1_c.getUuid());
    TransferBo transferBo1 = new TransferBo();
    transferBo1.setId(c1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo1 = createTransferWorkflowBo("e", "2");
    transferBo1.setTransferWorkflowBo(transferWorkflowBo1);
    workflowManager.transfer(transferBo1);

    // --------------------------------------------------------------------------------

    Workflow revoke_c1 = workflowManager.queryBySourceNodeId(c1.getId());
    Workflow revoke_c1_result = workflowManager.revokeTransfer(revoke_c1.getId());

    // --------------------------------------------------------------------------------

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(c1.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));


    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "b"),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, "c")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_c1_result;
  }

  @Test
  void testTransfer1() {
//    doTestTransfer1();
  }

  private Workflow doTestTransfer1() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "2", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "2", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // ------------------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    TransferBo transferBo1 = new TransferBo();
    transferBo1.setId(b1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo1 = createTransferWorkflowBo("d", "2");
    transferBo1.setTransferWorkflowBo(transferWorkflowBo1);
    workflowManager.transfer(transferBo1);

    // ------------------------------------------------------------------------------------------

    Workflow revoke_b1 = workflowManager.queryBySourceNodeId(b1.getId());
    Workflow revoke_b1_result = workflowManager.revokeTransfer(revoke_b1.getId());

    // ------------------------------------------------------------------------------------------

    Workflow b2 = workflowManager.queryByUuid(revoke_b1_result.getUuid());
    TransferBo transferBo2 = new TransferBo();
    transferBo2.setId(b2.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo2 = createTransferWorkflowBo("d", "2");
    transferBo2.setTransferWorkflowBo(transferWorkflowBo2);
    workflowManager.transfer(transferBo2);

    // ------------------------------------------------------------------------------------------

    Workflow b3 = workflowManager.queryByUuid(revoke_b1_result.getUuid());
    Workflow revoke_b2 = workflowManager.queryBySourceNodeId(b3.getId());
    Workflow revoke_b2_result = workflowManager.revokeTransfer(revoke_b2.getId());

    // ------------------------------------------------------------------------------------------

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(b3.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));

    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, "b"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, "b")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_b2_result;
  }

  @Test
  void testTransfer2() {
//    doTestTransfer2();
  }

  private Workflow doTestTransfer2() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "2", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "2", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // ------------------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    TransferBo transferBo1 = new TransferBo();
    transferBo1.setId(b1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo1 = createTransferWorkflowBo("d", "2");
    transferBo1.setTransferWorkflowBo(transferWorkflowBo1);
    workflowManager.transfer(transferBo1);

    // ------------------------------------------------------------------------------------------

    Workflow d1 = workflowManager.queryByUuid(transferWorkflowBo1.getUuid());

    TransferBo transferBo2 = new TransferBo();
    transferBo2.setId(d1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo2 = createTransferWorkflowBo("e", "2");
    transferBo2.setTransferWorkflowBo(transferWorkflowBo2);
    workflowManager.transfer(transferBo2);

    // ------------------------------------------------------------------------------------------

    Workflow revoke_b1 = workflowManager.queryBySourceNodeId(d1.getId());
    Workflow revoke_b1_result = workflowManager.revokeTransfer(revoke_b1.getId());

    // ------------------------------------------------------------------------------------------

    Workflow d2 = workflowManager.queryByUuid(revoke_b1_result.getUuid());
    TransferBo transferBo3 = new TransferBo();
    transferBo3.setId(d2.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo3 = createTransferWorkflowBo("e", "2");
    transferBo3.setTransferWorkflowBo(transferWorkflowBo3);
    workflowManager.transfer(transferBo3);

    // ------------------------------------------------------------------------------------------

    Workflow b3 = workflowManager.queryByUuid(revoke_b1_result.getUuid());
    Workflow revoke_b2 = workflowManager.queryBySourceNodeId(b3.getId());
    Workflow revoke_b2_result = workflowManager.revokeTransfer(revoke_b2.getId());

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(b3.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));


    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "b"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, "d"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, "d")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_PASS, null),
            of(NODE_TYPE_HANDLE, "e", NODE_STATE_REVOKE_TRANSFER_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_b2_result;
  }

  @Test
  void testTransfer3() {
//    doTestTransfer3();
  }

  private Workflow doTestTransfer3() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "2", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "2", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    // ------------------------------------------------------------------------------------------

    Workflow b1 = workflowManager.queryByUuid(create_b.getUuid());

    TransferBo transferBo1 = new TransferBo();
    transferBo1.setId(b1.getId());
    TransferBo.TransferWorkflowBo transferWorkflowBo1 = createTransferWorkflowBo("d", "2");
    transferBo1.setTransferWorkflowBo(transferWorkflowBo1);
    workflowManager.transfer(transferBo1);

    // ------------------------------------------------------------------------------------------

    Workflow d = workflowManager.queryByUuid(transferWorkflowBo1.getUuid());

    ConvertToCountersignBo convertToCountersignBo1 = new ConvertToCountersignBo();
    convertToCountersignBo1.setId(d.getId());
    List<ConvertToCountersignBo.ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList1 = new ArrayList<>();
    convertToCountersignBo1.setConvertToCountersignWorkflowBoList(convertToCountersignWorkflowBoList1);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_b = createConvertToCountersignWorkflowBo("b", "1", null);
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_c = createConvertToCountersignWorkflowBo("c", "1", convert1_b.getUuid());
    ConvertToCountersignBo.ConvertToCountersignWorkflowBo convert1_d = createConvertToCountersignWorkflowBo(d, null);
    convertToCountersignWorkflowBoList1.add(convert1_b);
    convertToCountersignWorkflowBoList1.add(convert1_c);
    convertToCountersignWorkflowBoList1.add(convert1_d);

    workflowManager.convertToCountersign(convertToCountersignBo1);

    // ------------------------------------------------------------------------------------------

    Workflow revoke_d1 = workflowManager.queryBySourceNodeId(d.getId());
    Workflow revoke_d1_result = workflowManager.revokeConvertToCountersign(revoke_d1.getId());

    // ------------------------------------------------------------------------------------------

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(d.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));


    List<TreeSkeletonBo> actualLevel = workflowTree.levelToString();
    ArrayList<TreeSkeletonBo> expectedLevel = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, "a"),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, "b"),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, "b")
    );
    Assertions.assertEquals(expectedLevel, actualLevel);

    List<TreeSkeletonBo> actualPre = workflowTree.preToString();
    ArrayList<TreeSkeletonBo> expectedPre = ArrayUtils.asArrayList(
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "a", NODE_STATE_READY, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_PASS, null),
            of(NODE_TYPE_OR_COUNTERSIGN, null, NODE_STATE_BLOCKING, null),
            of(NODE_TYPE_AND_COUNTERSIGN, null, NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "b", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "c", NODE_STATE_REVOKE_CONVERT_TO_COUNTERSIGN_REJECT, null),
            of(NODE_TYPE_HANDLE, "d", NODE_STATE_READY, null)
    );
    Assertions.assertEquals(expectedPre, actualPre);

    return revoke_d1_result;
  }

  @Test
  void testConvertToCountersignPass0() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    Workflow a = workflowManager.queryByUuid(create_a.getUuid());
    Workflow b = workflowManager.queryByUuid(create_b.getUuid());

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    workflowManager.pass(a.getId());
    workflowManager.pass(b.getId());

    a = workflowManager.queryByUuid(create_a.getUuid());
    b = workflowManager.queryByUuid(create_b.getUuid());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignPass1() {
    Workflow b = doTestConvertToCountersign1();

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(b.getId());
    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignPass2() {
    Workflow c = doTestConvertToCountersign2();
    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "依赖的节点未通过");

    Workflow orCountersign = workflowManager.queryById(workflowManager.queryById(c.getParentNode()).getParentNode());
    Long bId = orCountersign.getDependentNode();
    Workflow andCountersign = workflowManager.queryById(orCountersign.getParentNode());
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "依赖的节点未通过");

    Long aId = andCountersign.getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(bId);
    workflowManager.pass(c.getId());

    List<Workflow> workflowList = workflowManager.queryByParentNode(andCountersign.getId());
    workflowList.removeIf(a -> Objects.equals(bId, a.getId()));
    workflowList.removeIf(a -> Objects.equals(orCountersign.getId(), a.getId()));


    Workflow a = workflowManager.queryById(aId);
    Workflow b = workflowManager.queryById(bId);
    c = workflowManager.queryById(c.getId());
    Workflow d = workflowManager.queryById(workflowList.get(0).getId());
    workflowManager.pass(d.getId());
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignPass3() {
    Workflow c = doTestConvertToCountersign3();
    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "依赖的节点未通过");

    Workflow orCountersign = workflowManager.queryById(c.getParentNode());
    Long bId = orCountersign.getDependentNode();
    Workflow andCountersign = workflowManager.queryById(orCountersign.getParentNode());
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "依赖的节点未通过");

    Long aId = andCountersign.getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(bId);
    workflowManager.pass(c.getId());

    List<Workflow> workflowList = workflowManager.queryByParentNode(andCountersign.getId());
    workflowList.removeIf(a -> Objects.equals(bId, a.getId()));
    workflowList.removeIf(a -> Objects.equals(orCountersign.getId(), a.getId()));


    Workflow a = workflowManager.queryById(aId);
    Workflow b = workflowManager.queryById(bId);
    c = workflowManager.queryById(c.getId());
    Workflow d = workflowManager.queryById(workflowList.get(0).getId());
    workflowManager.pass(d.getId());
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testTransfer1Pass() {
    Workflow b = doTestTransfer1();
    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(b.getId());
    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testTransfer2Pass() {
    Workflow d = doTestTransfer2();
    Workflow finalD = d;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(workflowManager.queryById(d.getParentNode()).getParentNode()).getParentNode()).getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(d.getId());
    Workflow a = workflowManager.queryById(aId);
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testTransfer3Pass() {
    Workflow d = doTestTransfer3();
    Workflow finalD = d;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(d.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.pass(aId);
    workflowManager.pass(d.getId());
    Workflow a = workflowManager.queryById(aId);
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_PASS, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignReject0() {
    CreateWorkflowBo create_a = createCreateWorkflowBo("a", "1", null);
    CreateWorkflowBo create_b = createCreateWorkflowBo("b", "1", create_a.getUuid());
    workflowManager.createAndCountersign(ArrayUtils.asArrayList(create_a, create_b));

    Workflow a = workflowManager.queryByUuid(create_a.getUuid());
    Workflow b = workflowManager.queryByUuid(create_b.getUuid());

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    workflowManager.reject(a.getId());

    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "该节点不是待处理状态");

    a = workflowManager.queryByUuid(create_a.getUuid());
    b = workflowManager.queryByUuid(create_b.getUuid());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignReject1() {
    Workflow b = doTestConvertToCountersign1();

    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.reject(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.reject(aId);

    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "该节点不是待处理状态");

    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());

    WorkflowTree workflowTree = workflowManager.queryWorkflowTree(a.getGroupId());
    System.out.println(JacksonUtils.toStr(workflowTree));
  }

  @Test
  void testConvertToCountersignReject2_1() {
    Workflow c = doTestConvertToCountersign2();
    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "依赖的节点未通过");

    Workflow orCountersign = workflowManager.queryById(workflowManager.queryById(c.getParentNode()).getParentNode());
    Long bId = orCountersign.getDependentNode();
    Workflow andCountersign = workflowManager.queryById(orCountersign.getParentNode());
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "依赖的节点未通过");

    Long aId = andCountersign.getDependentNode();

    workflowManager.reject(aId);

    List<Workflow> workflowList = workflowManager.queryByParentNode(andCountersign.getId());
    workflowList.removeIf(a -> Objects.equals(bId, a.getId()));
    workflowList.removeIf(a -> Objects.equals(orCountersign.getId(), a.getId()));

    Workflow a = workflowManager.queryById(aId);
    Workflow b = workflowManager.queryById(bId);
    c = workflowManager.queryById(c.getId());
    Workflow d = workflowManager.queryById(workflowList.get(0).getId());

    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());

  }

  @Test
  void testConvertToCountersignReject2_2() {
    Workflow c = doTestConvertToCountersign2();
    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "依赖的节点未通过");

    Workflow orCountersign = workflowManager.queryById(workflowManager.queryById(c.getParentNode()).getParentNode());
    Long bId = orCountersign.getDependentNode();
    Workflow andCountersign = workflowManager.queryById(orCountersign.getParentNode());
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "依赖的节点未通过");

    Long aId = andCountersign.getDependentNode();

    workflowManager.pass(aId);

    List<Workflow> workflowList = workflowManager.queryByParentNode(andCountersign.getId());
    workflowList.removeIf(a -> Objects.equals(bId, a.getId()));
    workflowList.removeIf(a -> Objects.equals(orCountersign.getId(), a.getId()));

    Workflow a = workflowManager.queryById(aId);
    workflowManager.reject(bId);
    Workflow b = workflowManager.queryById(bId);
    c = workflowManager.queryById(c.getId());
    Workflow d = workflowManager.queryById(workflowList.get(0).getId());

    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_PASS, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testConvertToCountersignReject3() {
    Workflow c = doTestConvertToCountersign3();
    Workflow finalC = c;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "依赖的节点未通过");

    Workflow orCountersign = workflowManager.queryById(c.getParentNode());
    Long bId = orCountersign.getDependentNode();
    Workflow andCountersign = workflowManager.queryById(orCountersign.getParentNode());
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "依赖的节点未通过");

    Long aId = andCountersign.getDependentNode();
    workflowManager.reject(aId);
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(bId);
      }
    }, "该节点不是待处理状态");

    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalC.getId());
      }
    }, "该节点不是待处理状态");

    List<Workflow> workflowList = workflowManager.queryByParentNode(andCountersign.getId());
    workflowList.removeIf(a -> Objects.equals(bId, a.getId()));
    workflowList.removeIf(a -> Objects.equals(orCountersign.getId(), a.getId()));


    Workflow a = workflowManager.queryById(aId);
    Workflow b = workflowManager.queryById(bId);
    c = workflowManager.queryById(c.getId());
    Workflow d = workflowManager.queryById(workflowList.get(0).getId());
    Workflow finalD = d;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "该节点不是待处理状态");
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, c.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testTransferReject1() {
    Workflow b = doTestTransfer1();
    Workflow finalB = b;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(b.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.reject(aId);
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalB.getId());
      }
    }, "依赖的节点未通过");
    Workflow a = workflowManager.queryById(aId);
    b = workflowManager.queryById(b.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, b.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testTransferReject2() {
    Workflow d = doTestTransfer2();
    Workflow finalD = d;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(workflowManager.queryById(d.getParentNode()).getParentNode()).getParentNode()).getDependentNode();
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.reject(finalD.getId());
      }
    }, "依赖的节点未通过");
    workflowManager.reject(aId);
    Workflow a = workflowManager.queryById(aId);
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  @Test
  void testTransferReject3() {
    Workflow d = doTestTransfer3();
    Workflow finalD = d;
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "依赖的节点未通过");

    Long aId = workflowManager.queryById(workflowManager.queryById(d.getParentNode()).getParentNode()).getDependentNode();
    workflowManager.reject(aId);
    Assertions.assertThrows(ServiceException.class, new Executable() {
      @Override
      public void execute() throws Throwable {
        workflowManager.pass(finalD.getId());
      }
    }, "该节点不是待处理状态");
    Workflow a = workflowManager.queryById(aId);
    d = workflowManager.queryById(d.getId());
    Workflow parent = workflowManager.queryById(a.getParentNode());

    Assertions.assertEquals(NODE_STATE_REJECT, a.getNodeState());
    Assertions.assertEquals(NODE_STATE_AND_SKIP, d.getNodeState());
    Assertions.assertEquals(NODE_STATE_REJECT, parent.getNodeState());
  }

  private String generateUuid() {
    return UUID.randomUUID().toString().replace("-", "");
  }

  @AfterEach
  void afterEach() {
    SimpleBaseModel.popUser();
  }

}
