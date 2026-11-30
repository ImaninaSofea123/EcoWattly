package com.example.ecowattly;

public class BillCalculator {

    // Calculate charges based on electricity usage blocks
    public static double[] calculateBlocks(int unit) {

        double[] charges = new double[4];

        int remaining = unit;

        // First 200 kWh
        int block1 = Math.min(remaining, 200);
        charges[0] = block1 * 0.218;
        remaining -= block1;

        // Next 100 kWh
        int block2 = Math.min(remaining, 100);
        charges[1] = block2 * 0.334;
        remaining -= block2;

        // Next 300 kWh
        int block3 = Math.min(remaining, 300);
        charges[2] = block3 * 0.516;
        remaining -= block3;

        // Next 300 kWh
        int block4 = Math.min(remaining, 300);
        charges[3] = block4 * 0.546;

        return charges;
    }

    // Calculate total electricity charges
    public static double calculateTotal(int unit) {

        double[] charges = calculateBlocks(unit);

        return charges[0] + charges[1]
                + charges[2] + charges[3];
    }

    // Automatically determine rebate percentage
    public static double calculateRebateRate(int unit) {

        if (unit <= 200) {
            return 5.0;
        } else if (unit <= 300) {
            return 4.0;
        } else if (unit <= 600) {
            return 3.0;
        } else if (unit <= 900) {
            return 2.0;
        } else {
            return 1.0;
        }
    }

    // Calculate rebate amount in RM
    public static double calculateRebateAmount(
            double total, double rebateRate) {

        return total * rebateRate / 100.0;
    }

    // Calculate final cost after rebate
    public static double calculateFinal(
            double total, double rebateAmount) {

        return total - rebateAmount;
    }
}
