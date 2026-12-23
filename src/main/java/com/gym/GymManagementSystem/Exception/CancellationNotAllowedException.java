package com.gym.GymManagementSystem.Exception;

public class CancellationNotAllowedException extends RuntimeException {
    public CancellationNotAllowedException(String message){
        super(message);
    }
}
