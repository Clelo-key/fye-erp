package cn.fye.module.system.service;

import java.util.Scanner;

/**
 *@Author: Fly
 *@CreateTime: 2026-05-08
 *@Version: 1.0
 */
public class Main {
	public static void main(String[] args) {
		Scanner in = new Scanner(System.in);
		int count =0;
		// 注意 hasNext 和 hasNextLine 的区别
		while (in.hasNextInt()) { // 注意 while 处理多个 case
			int a = in.nextInt();
			int b = in.nextInt();
			// 1 ... 10
			for(int i=a;i<b;i++){
				String s = String.valueOf(i);
				if (s.length() == 1){
					count++;
					continue;
				}
				if (s.charAt(0) == s.charAt(s.length()-1)){
					count++;
				}
			}

			System.out.println(count);
		}
	}
}