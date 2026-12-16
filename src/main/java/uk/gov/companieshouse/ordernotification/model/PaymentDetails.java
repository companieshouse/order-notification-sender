package uk.gov.companieshouse.ordernotification.model;

public record PaymentDetails(String paymentReference, String amountPaid, String paymentDate) {

    public static PaymentDetailsBuilder builder() {
        return new PaymentDetailsBuilder();
    }

    public static class PaymentDetailsBuilder {

        private String paymentReference;
        private String amountPaid;
        private String paymentDate;

        public PaymentDetailsBuilder withPaymentReference(String paymentReference) {
            this.paymentReference = paymentReference;
            return this;
        }

        public PaymentDetailsBuilder withAmountPaid(String amountPaid) {
            this.amountPaid = amountPaid;
            return this;
        }

        public PaymentDetailsBuilder withPaymentDate(String paymentDate) {
            this.paymentDate = paymentDate;
            return this;
        }

        public PaymentDetails build() {
            return new PaymentDetails(paymentReference, amountPaid, paymentDate);
        }
    }

}
