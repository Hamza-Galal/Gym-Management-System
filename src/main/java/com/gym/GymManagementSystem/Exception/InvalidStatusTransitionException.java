package com.gym.GymManagementSystem.Exception;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message){
        super(message);
    }
}
