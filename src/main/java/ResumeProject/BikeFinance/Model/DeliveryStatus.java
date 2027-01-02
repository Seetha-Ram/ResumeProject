package ResumeProject.BikeFinance.Model;


public enum DeliveryStatus {
    BROADCASTED,       // Alert sent to nearby friends, waiting for someone to accept
    ASSIGNED,          // One friend claimed the order
    PICKED_UP,
    OUT_FOR_DELIVERY,
    DELIVERED
}