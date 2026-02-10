package com.jd.reconciliation.dto;

import java.util.List;

/**
 * 画布布局保存请求DTO
 *
 * @author reconciliation-platform
 */
public class LayoutSaveRequest {

    /**
     * 节点列表
     */
    private List<NodeLayout> nodes;

    /**
     * 连线列表
     */
    private List<EdgeLayout> edges;

    // Getters and Setters

    public List<NodeLayout> getNodes() {
        return nodes;
    }

    public void setNodes(List<NodeLayout> nodes) {
        this.nodes = nodes;
    }

    public List<EdgeLayout> getEdges() {
        return edges;
    }

    public void setEdges(List<EdgeLayout> edges) {
        this.edges = edges;
    }

    public static class NodeLayout {
        private String id;
        private Integer positionX;
        private Integer positionY;

        // Getters and Setters

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Integer getPositionX() {
            return positionX;
        }

        public void setPositionX(Integer positionX) {
            this.positionX = positionX;
        }

        public Integer getPositionY() {
            return positionY;
        }

        public void setPositionY(Integer positionY) {
            this.positionY = positionY;
        }
    }

    public static class EdgeLayout {
        private String id;
        private String source;
        private String target;

        // Getters and Setters

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getSource() {
            return source;
        }

        public void setSource(String source) {
            this.source = source;
        }

        public String getTarget() {
            return target;
        }

        public void setTarget(String target) {
            this.target = target;
        }
    }
}
