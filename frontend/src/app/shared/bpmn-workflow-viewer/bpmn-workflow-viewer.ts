import { CommonModule } from '@angular/common';
import { AfterViewInit, Component, ElementRef, Input, OnChanges, OnDestroy, SimpleChanges, ViewChild } from '@angular/core';
import NavigatedViewer from 'bpmn-js/lib/NavigatedViewer';

const EVENT_APPROVAL_BPMN = `<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL" xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI" xmlns:dc="http://www.omg.org/spec/DD/20100524/DC" xmlns:di="http://www.omg.org/spec/DD/20100524/DI" id="Definitions_EventApproval" targetNamespace="https://eventra.local/bpmn">
 <bpmn:process id="event_approval_process" name="Duyệt sự kiện" isExecutable="true">
  <bpmn:startEvent id="StartEvent_Submit" name="Maker gửi duyệt"><bpmn:outgoing>Flow_Submit</bpmn:outgoing></bpmn:startEvent>
  <bpmn:serviceTask id="Task_SetPending" name="Ghi nhận chờ duyệt"><bpmn:incoming>Flow_Submit</bpmn:incoming><bpmn:outgoing>Flow_Review</bpmn:outgoing></bpmn:serviceTask>
  <bpmn:userTask id="Task_CheckerReview" name="Checker xem xét"><bpmn:incoming>Flow_Review</bpmn:incoming><bpmn:outgoing>Flow_Decision</bpmn:outgoing></bpmn:userTask>
  <bpmn:exclusiveGateway id="Gateway_Decision" name="Kết quả"><bpmn:incoming>Flow_Decision</bpmn:incoming><bpmn:outgoing>Flow_Approved</bpmn:outgoing><bpmn:outgoing>Flow_Rejected</bpmn:outgoing></bpmn:exclusiveGateway>
  <bpmn:endEvent id="EndEvent_Approved" name="Xuất bản"><bpmn:incoming>Flow_Approved</bpmn:incoming></bpmn:endEvent>
  <bpmn:endEvent id="EndEvent_Rejected" name="Từ chối"><bpmn:incoming>Flow_Rejected</bpmn:incoming></bpmn:endEvent>
  <bpmn:sequenceFlow id="Flow_Submit" sourceRef="StartEvent_Submit" targetRef="Task_SetPending"/><bpmn:sequenceFlow id="Flow_Review" sourceRef="Task_SetPending" targetRef="Task_CheckerReview"/><bpmn:sequenceFlow id="Flow_Decision" sourceRef="Task_CheckerReview" targetRef="Gateway_Decision"/><bpmn:sequenceFlow id="Flow_Approved" name="Duyệt" sourceRef="Gateway_Decision" targetRef="EndEvent_Approved"/><bpmn:sequenceFlow id="Flow_Rejected" name="Từ chối" sourceRef="Gateway_Decision" targetRef="EndEvent_Rejected"/>
 </bpmn:process>
 <bpmndi:BPMNDiagram id="Diagram_EventApproval"><bpmndi:BPMNPlane id="Plane_EventApproval" bpmnElement="event_approval_process">
  <bpmndi:BPMNShape id="Shape_Start" bpmnElement="StartEvent_Submit"><dc:Bounds x="120" y="170" width="36" height="36"/></bpmndi:BPMNShape><bpmndi:BPMNShape id="Shape_Pending" bpmnElement="Task_SetPending"><dc:Bounds x="210" y="148" width="130" height="80"/></bpmndi:BPMNShape><bpmndi:BPMNShape id="Shape_Checker" bpmnElement="Task_CheckerReview"><dc:Bounds x="400" y="148" width="140" height="80"/></bpmndi:BPMNShape><bpmndi:BPMNShape id="Shape_Gateway" bpmnElement="Gateway_Decision" isMarkerVisible="true"><dc:Bounds x="600" y="163" width="50" height="50"/></bpmndi:BPMNShape><bpmndi:BPMNShape id="Shape_Approved" bpmnElement="EndEvent_Approved"><dc:Bounds x="730" y="90" width="36" height="36"/></bpmndi:BPMNShape><bpmndi:BPMNShape id="Shape_Rejected" bpmnElement="EndEvent_Rejected"><dc:Bounds x="730" y="240" width="36" height="36"/></bpmndi:BPMNShape>
  <bpmndi:BPMNEdge id="Edge_Submit" bpmnElement="Flow_Submit"><di:waypoint x="156" y="188"/><di:waypoint x="210" y="188"/></bpmndi:BPMNEdge><bpmndi:BPMNEdge id="Edge_Review" bpmnElement="Flow_Review"><di:waypoint x="340" y="188"/><di:waypoint x="400" y="188"/></bpmndi:BPMNEdge><bpmndi:BPMNEdge id="Edge_Decision" bpmnElement="Flow_Decision"><di:waypoint x="540" y="188"/><di:waypoint x="600" y="188"/></bpmndi:BPMNEdge><bpmndi:BPMNEdge id="Edge_Approved" bpmnElement="Flow_Approved"><di:waypoint x="625" y="163"/><di:waypoint x="625" y="108"/><di:waypoint x="730" y="108"/></bpmndi:BPMNEdge><bpmndi:BPMNEdge id="Edge_Rejected" bpmnElement="Flow_Rejected"><di:waypoint x="625" y="213"/><di:waypoint x="625" y="258"/><di:waypoint x="730" y="258"/></bpmndi:BPMNEdge>
 </bpmndi:BPMNPlane></bpmndi:BPMNDiagram>
</bpmn:definitions>`;

@Component({
  selector: 'app-bpmn-workflow-viewer',
  standalone: true,
  imports: [CommonModule],
  template: `<div class="workflow-viewer" #canvas aria-label="Sơ đồ quy trình duyệt sự kiện"></div><p class="workflow-error" *ngIf="error">Không hiển thị được sơ đồ quy trình.</p>`,
  styles: [`.workflow-viewer{height:250px;width:100%;background:#fff;border:1px solid #eceaf2;border-radius:10px;overflow:hidden}.workflow-error{color:#a23232;font-size:12px}`],
})
export class BpmnWorkflowViewer implements AfterViewInit, OnChanges, OnDestroy {
  @Input() status = 'DRAFT';
  @ViewChild('canvas', { static: true }) private canvas!: ElementRef<HTMLDivElement>;
  error = false;
  private viewer?: NavigatedViewer;
  private ready = false;

  ngAfterViewInit(): void {
    this.viewer = new NavigatedViewer({ container: this.canvas.nativeElement });
    this.ready = true;
    void this.render();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['status'] && this.ready) void this.render();
  }

  ngOnDestroy(): void { this.viewer?.destroy(); }

  private async render(): Promise<void> {
    if (!this.viewer) return;
    try {
      await this.viewer.importXML(EVENT_APPROVAL_BPMN);
      const canvas = this.viewer.get('canvas') as { addMarker(id: string, marker: string): void; zoom(value: string): void };
      const active = this.status === 'PENDING_APPROVAL' ? 'Task_CheckerReview'
        : this.status === 'PUBLISHED' ? 'EndEvent_Approved'
        : this.status === 'REJECTED' ? 'EndEvent_Rejected'
        : this.status === 'DRAFT' ? 'StartEvent_Submit' : 'Gateway_Decision';
      canvas.addMarker(active, 'workflow-active');
      canvas.zoom('fit-viewport');
      this.error = false;
    } catch {
      this.error = true;
    }
  }
}
