package cn.addenda.biz.workflow.bo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString
public class TransferBo {

  private Long id;

  private TransferWorkflowBo transferWorkflowBo;

  @Setter
  @Getter
  @ToString
  public static class TransferWorkflowBo {

    private String candidate;

    private String nodeTitle;

    private String nodeDescription;

    private String bizId;

    private String uuid;

  }

}
