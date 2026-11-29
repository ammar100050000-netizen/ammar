package com.bahri.battery;
interface IControl {
 void destroy() = 16777114;
 int uid() = 0;
 String stopApp(String packageName, int userId) = 1;
}