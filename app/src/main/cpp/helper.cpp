// cvixhelper <pid> <shmPath>
#include <cstdio>
#include <cstdlib>
#include <cstdint>
#include <cstring>
#include <atomic>
#include <fcntl.h>
#include <unistd.h>
#include <sys/mman.h>
#include <sys/stat.h>

static constexpr size_t MAX_READ = 64 * 1024;

struct Shm {
    std::atomic<int> cmd;
    std::atomic<int> done;
    uint64_t addr;
    uint32_t size;
    int32_t  result;
    uint8_t  data[MAX_READ];
};

int main(int argc, char** argv) {
    if (argc < 3) return 1;
    int pid = atoi(argv[1]);
    const char* path = argv[2];

    int fd = open(path, O_RDWR);
    if (fd < 0) return 2;
    chmod(path, 0666);

    auto* shm = (Shm*)mmap(nullptr, sizeof(Shm), PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
    if (shm == MAP_FAILED) return 3;

    char memPath[64];
    snprintf(memPath, sizeof(memPath), "/proc/%d/mem", pid);
    int mem = open(memPath, O_RDONLY);
    shm->result = (mem < 0) ? -2 : 0;
    shm->cmd.store(0);
    shm->done.store(1);
    if (mem < 0) { sleep(3); return 4; }

    for (;;) {
        int c = shm->cmd.load(std::memory_order_acquire);
        if (c == 0) { usleep(300); continue; }
        if (c == 2) break;
        uint32_t n = shm->size > MAX_READ ? MAX_READ : shm->size;
        ssize_t r = pread(mem, shm->data, n, (off_t)shm->addr);
        shm->result = (int32_t)r;
        shm->cmd.store(0);
        shm->done.store(1);
    }
    munmap(shm, sizeof(Shm));
    close(mem);
    close(fd);
    return 0;
}
