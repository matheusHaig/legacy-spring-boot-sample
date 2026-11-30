package com.techbookstore.app.dto;

import com.techbookstore.app.mapper.*;
import org.springframework.web.bind.annotation.*;

public class StatusCountResponse {
    private Long pending;
    private Long confirmed;
    private Long picking;
    private Long shipped;
    private Long delivered;
    private Long cancelled;

    public Long getPending() { return pending; }
    public void setPending(Long pending) { this.pending = pending; }
    public Long getConfirmed() { return confirmed; }
    public void setConfirmed(Long confirmed) { this.confirmed = confirmed; }
    public Long getPicking() { return picking; }
    public void setPicking(Long picking) { this.picking = picking; }
    public Long getShipped() { return shipped; }
    public void setShipped(Long shipped) { this.shipped = shipped; }
    public Long getDelivered() { return delivered; }
    public void setDelivered(Long delivered) { this.delivered = delivered; }
    public Long getCancelled() { return cancelled; }
    public void setCancelled(Long cancelled) { this.cancelled = cancelled; }
}
