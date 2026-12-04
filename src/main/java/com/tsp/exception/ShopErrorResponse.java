package com.tsp.exception;

public class ShopErrorResponse {
    private boolean success;
    private int status;
    private String message;
    private long timeStamp;

    public ShopErrorResponse() {}

    public boolean getSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public long getTimeStamp() { return timeStamp; }
    public void setTimeStamp(long timeStamp) { this.timeStamp = timeStamp; }
}
