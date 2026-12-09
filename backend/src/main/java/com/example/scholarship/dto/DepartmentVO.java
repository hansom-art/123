package com.example.scholarship.dto;

/**
 * 系出参
 */
public class DepartmentVO {

    private Long id;
    private String name;
    /** 该系下的班级数（列表展示用） */
    private Integer classCount;
    /** 是否允许删除：班级数、名额数、辅导员数都为 0 才允许 */
    private Boolean canDelete;
    /** 不能删除的原因，可删除时为 null */
    private String deleteBlockReason;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getClassCount() {
        return classCount;
    }

    public void setClassCount(Integer classCount) {
        this.classCount = classCount;
    }

    public Boolean getCanDelete() {
        return canDelete;
    }

    public void setCanDelete(Boolean canDelete) {
        this.canDelete = canDelete;
    }

    public String getDeleteBlockReason() {
        return deleteBlockReason;
    }

    public void setDeleteBlockReason(String deleteBlockReason) {
        this.deleteBlockReason = deleteBlockReason;
    }
}
