package cn.addenda.biz.workflow.bo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Setter
@Getter
@ToString
public class ConvertToCountersignBo {

  private Long id;

  private List<ConvertToCountersignWorkflowBo> convertToCountersignWorkflowBoList;

  @Setter
  @Getter
  @ToString
  public static class ConvertToCountersignWorkflowBo {

    private String candidate;

    private String nodeTitle;

    private String nodeDescription;

    private String bizId;

    private String uuid;

    private String dependentUuid;
  }

}
