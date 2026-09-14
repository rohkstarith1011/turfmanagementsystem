export interface CancellationPolicyResponseDTO {
  policyId: string;
  facilityId: string;
  fullRefundHours: number;
  partialRefundHours: number;
  limitedRefundHours: number;
  fullRefundPercentage: number;
  partialRefundPercentage: number;
  limitedRefundPercentage: number;
  minimumRefundPercentage: number;
  status: string;
}
