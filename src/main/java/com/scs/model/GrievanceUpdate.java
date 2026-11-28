package com.scs.model;

import java.sql.Timestamp;

/** One entry in a grievance's timeline: a status change and/or a remark. */
public class GrievanceUpdate {
    private int updateId;
    private int grievanceId;
    private int userId;
    private String authorLabel;     // already masked for anonymous students
    private boolean byAdmin;
    private String oldStatus;
    private String newStatus;
    private String remark;
    private Timestamp createdAt;

    public boolean isStatusChange() { return newStatus != null && !newStatus.equals(oldStatus); }
    public String getNewStatusLabel() { return Grievance.STATUSES.getOrDefault(newStatus, newStatus); }

    public int getUpdateId() { return updateId; }
    public void setUpdateId(int updateId) { this.updateId = updateId; }
    public int getGrievanceId() { return grievanceId; }
    public void setGrievanceId(int grievanceId) { this.grievanceId = grievanceId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getAuthorLabel() { return authorLabel; }
    public void setAuthorLabel(String authorLabel) { this.authorLabel = authorLabel; }
    public boolean isByAdmin() { return byAdmin; }
    public void setByAdmin(boolean byAdmin) { this.byAdmin = byAdmin; }
    public String getOldStatus() { return oldStatus; }
    public void setOldStatus(String oldStatus) { this.oldStatus = oldStatus; }
    public String getNewStatus() { return newStatus; }
    public void setNewStatus(String newStatus) { this.newStatus = newStatus; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
