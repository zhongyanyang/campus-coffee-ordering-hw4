package edu.cqu.coffee.svc.paygw;
public interface PaymentGateway {
    enum Status { SUCCESS, PENDING, FAILED, UNKNOWN, REVERSED }
    record Result(Status status,String transactionId,String code) {
        public static Result unknown(String code) { return new Result(Status.UNKNOWN,null,code); }
    }
    boolean configured();
    void ensureReady();
    int requestFee();
    Result pay(String payNo,int fee,String authCode,String description);
    Result query(String payNo,int fee);
    Result reverse(String payNo);
}
