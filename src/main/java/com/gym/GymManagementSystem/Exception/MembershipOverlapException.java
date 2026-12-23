package com.gym.GymManagementSystem.Exception;

public class MembershipOverlapException extends BusinessRuleException {
    public MembershipOverlapException(String message){
        super(message);
    }
}
