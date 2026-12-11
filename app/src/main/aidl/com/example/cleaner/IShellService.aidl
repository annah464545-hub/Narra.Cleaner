package com.example.cleaner;

interface IShellService {
    void destroy() = 16777114; // Shizukuが予約しているトランザクションID
    String exec(String command) = 1;
}
