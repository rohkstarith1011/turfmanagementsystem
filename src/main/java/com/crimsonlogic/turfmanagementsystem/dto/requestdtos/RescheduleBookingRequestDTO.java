package com.crimsonlogic.turfmanagementsystem.dto.requestdtos;

import java.time.LocalDate;
import java.time.LocalTime;

public class RescheduleBookingRequestDTO {

    private String newSlotId;
    private LocalDate bookingDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String playingAreaId;

    public String getNewSlotId() {
        return newSlotId;
    }

    public void setNewSlotId(String newSlotId) {
        this.newSlotId = newSlotId;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getPlayingAreaId() {
        return playingAreaId;
    }

    public void setPlayingAreaId(String playingAreaId) {
        this.playingAreaId = playingAreaId;
    }
}