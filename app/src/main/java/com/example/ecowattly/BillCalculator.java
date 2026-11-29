package com.example.ecowattly;

public class BillCalculator {

    public static double[] calculateBlocks(int unit) {

        double[] charges = new double[4];

        int remaining = unit;

        int block1 = Math.min(remaining, 200);
        charges[0] = block1 * 0.218;
        remaining -= block1;

        int block2 = Math.min(remaining, 100);
        charges[1] = block2 * 0.334;
        remaining -= block2;

        int block3 = Math.min(remaining, 300);
        charges[2] = block3 * 0.516;
        remaining -= block3;

        // 601 - 1000 kWh
        charges[3] = remaining * 0.546;

        return charges;
    }

    public static double calculateTotal(int unit) {

        double[] charges = calculateBlocks(unit);

        return charges[0] + charges[1]
                + charges[2] + charges[3];
    }

    public static double calculateFinal(
            double total, double rebate) {

        return total - (total * rebate / 100.0);
    }
}

