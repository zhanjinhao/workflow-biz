package cn.addenda.biz.workflow.bo;

import cn.addenda.component.base.string.Slf4jUtils;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Objects;

@Setter
@Getter
@ToString
public class TreeSkeletonBo {

  private String nodeType;
  private String candidate;
  private String nodeState;
  private String dependentCandidate;

  public static TreeSkeletonBo of(String nodeType, String candidate, String nodeState) {
    TreeSkeletonBo treeSkeletonBo = new TreeSkeletonBo();
    treeSkeletonBo.setNodeType(nodeType);
    treeSkeletonBo.setCandidate(candidate);
    treeSkeletonBo.setNodeState(nodeState);
    return treeSkeletonBo;
  }

  public static TreeSkeletonBo of(String nodeType, String candidate, String nodeState, String dependentCandidate) {
    TreeSkeletonBo treeSkeletonBo = new TreeSkeletonBo();
    treeSkeletonBo.setNodeType(nodeType);
    treeSkeletonBo.setCandidate(candidate);
    treeSkeletonBo.setNodeState(nodeState);
    treeSkeletonBo.setDependentCandidate(dependentCandidate);
    return treeSkeletonBo;
  }

  public String toString2() {
    return Slf4jUtils.format("[{},{},{}]", nodeType, candidate, dependentCandidate);
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (o == null || getClass() != o.getClass()) return false;
    TreeSkeletonBo that = (TreeSkeletonBo) o;
    return Objects.equals(nodeType, that.nodeType)
            && Objects.equals(candidate, that.candidate)
            && Objects.equals(nodeState, that.nodeState)
            && Objects.equals(dependentCandidate, that.dependentCandidate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(nodeType, candidate, nodeState, dependentCandidate);
  }

}
