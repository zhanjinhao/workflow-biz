package cn.addenda.biz.workflow.bo;

import cn.addenda.biz.workflow.entity.Workflow;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

@Setter
@Getter
@ToString
public class WorkflowTree extends Workflow {

  private List<WorkflowTree> children = new ArrayList<>();

  public List<TreeSkeletonBo> levelToString() {
    List<TreeSkeletonBo> result = new ArrayList<>();
    Queue<WorkflowTree> queue = new ArrayDeque<>();
    queue.offer(this);
    TreeSkeletonBo pre = null;
    while (!queue.isEmpty()) {
      WorkflowTree poll = queue.poll();
      TreeSkeletonBo bo = TreeSkeletonBo.of(poll.getNodeType(), poll.getCandidate(), poll.getNodeState());
      result.add(bo);
      if (pre != null && poll.getDependentNode() != null) {
        bo.setDependentCandidate(pre.getCandidate());
      }
      // todo 真实业务中，这里应该是依赖的节点ID。此实现是为了单元测试。
      pre = bo;
      for (WorkflowTree child : poll.getChildren()) {
        queue.offer(child);
      }
    }

    return result;
  }

  public List<TreeSkeletonBo> preToString() {
    // 中序输出
    List<TreeSkeletonBo> result = new ArrayList<>();
    preOrderTraversal(this, result);
    return result;
  }

  private void preOrderTraversal(WorkflowTree node, List<TreeSkeletonBo> result) {
    if (node == null) {
      return;
    }

    // 先访问当前节点（根）
    result.add(TreeSkeletonBo.of(node.getNodeType(), node.getCandidate(), node.getNodeState(), null));

    // 然后递归访问所有子节点
    for (WorkflowTree child : node.getChildren()) {
      preOrderTraversal(child, result);
    }
  }

  public List<TreeSkeletonBo> postToString() {
    List<TreeSkeletonBo> result = new ArrayList<>();
    postOrderTraversal(this, result);
    return result;
  }

  private void postOrderTraversal(WorkflowTree node, List<TreeSkeletonBo> result) {
    if (node == null) {
      return;
    }

    // 先递归访问所有子节点
    for (WorkflowTree child : node.getChildren()) {
      postOrderTraversal(child, result);
    }

    // 最后访问当前节点（根）
    result.add(TreeSkeletonBo.of(node.getNodeType(), node.getCandidate(), node.getNodeState(), null));
  }

}
