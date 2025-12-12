package com.example.eldra.data.Repository;


public interface OnCompleteListener<T> {
    void onSuccess(T result);
    void onFailure(Exception e);
}