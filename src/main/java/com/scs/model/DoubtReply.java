package com.scs.model;

import java.sql.Timestamp;

/** MODULE 4 - a response to a doubt by a teacher or a classmate. */
public class DoubtReply {
    private int replyId;
    private int doubtId;
    private int userId;
    private String userName;
    private String userRole;
    private boolean userIsCr;
    private String content;
    private boolean accepted;
    private Timestamp createdAt;

    public boolean isByTeacher() { return "TEACHER".equals(userRole); }
    public String getRoleLabel() {
        if (isByTeacher()) return "Teacher";
        if ("ADMIN".equals(userRole)) return "Administrator";
        return userIsCr ? "CR" : "Student";
    }

    public int getReplyId() { return replyId; }
    public void setReplyId(int replyId) { this.replyId = replyId; }
    public int getDoubtId() { return doubtId; }
    public void setDoubtId(int doubtId) { this.doubtId = doubtId; }
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }
    public boolean isUserIsCr() { return userIsCr; }
    public void setUserIsCr(boolean userIsCr) { this.userIsCr = userIsCr; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isAccepted() { return accepted; }
    public void setAccepted(boolean accepted) { this.accepted = accepted; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
