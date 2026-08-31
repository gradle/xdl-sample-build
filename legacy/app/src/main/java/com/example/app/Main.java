package com.example.app;

import com.example.renderer.AsciiRenderer;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter a string: ");
        String input = scanner.hasNextLine() ? scanner.nextLine().trim() : "";
        if (input.isEmpty()) {
            System.err.println("No input provided; nothing to render.");
            System.exit(1);
        }
        System.out.println(new AsciiRenderer().renderLogo(input));
    }
}
