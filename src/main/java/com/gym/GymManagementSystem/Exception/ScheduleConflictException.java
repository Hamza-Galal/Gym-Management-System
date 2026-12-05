package com.gym.GymManagementSystem.Exception;

public class ScheduleConflictException extends RuntimeException {
    public ScheduleConflictException(String message){
        super(message);
    }
}
