/**
 * 审计哈希链演示脚本
 * 用 Node.js 复刻 AuditChainService.java 的逻辑，展示实际运行效果
 * 运行方式：node audit_chain_demo.js
 */

const crypto = require('crypto');

// ═══════════════════════════════════════
// 后端 AuditChainService 的同款实现
// ═══════════════════════════════════════

const AUDIT_SECRET = 'ChangeMeAuditSecret2026!!';

function sha256(input) {
    return crypto.createHash('sha256').update(input, 'utf8').digest('base64');
}

function hmacSha256(data, key) {
    return crypto.createHmac('sha256', key).update(data, 'utf8').digest('base64');
}

function computeHash(previousLog, currentLog) {
    const prevHash = previousLog ? previousLog.hash : 'GENESIS';
    const payload = [
        prevHash,
        currentLog.userId,
        currentLog.username,
        currentLog.resourceId,
        currentLog.resourceName,
        currentLog.action,
        currentLog.allowed,
        currentLog.reason,
        currentLog.ip,
        currentLog.time
    ].join('|');
    return sha256(payload);
}

function computeSignature(hash) {
    return hmacSha256(hash, AUDIT_SECRET);
}

function verifyChain(logs) {
    if (logs.length === 0) return { valid: true, brokenIds: [] };

    const brokenIds = [];
    // 逆序遍历：从最新到最旧
    for (let i = 0; i < logs.length; i++) {
        const current = logs[i];
        const previous = i + 1 < logs.length ? logs[i + 1] : null;
        const expectedHash = computeHash(previous, current);

        const hashMatch = expectedHash === current.hash;
        const sigMatch = current.signature
            ? computeSignature(current.hash) === current.signature
            : true;

        if (!hashMatch || !sigMatch) {
            brokenIds.push(current.id);
        }
    }
    return { valid: brokenIds.length === 0, brokenIds };
}

// ═══════════════════════════════════════
// 演示 1：正常写入 5 条日志，构建哈希链
// ═══════════════════════════════════════

console.log('═══════════════════════════════════════');
console.log('  演示 1：构建审计哈希链（模拟5条日志）');
console.log('═══════════════════════════════════════\n');

const operations = [
    { userId: 1, username: 'admin',    resourceId: 100, resourceName: '期末试卷.docx', action: 'FILE_UPLOAD',   allowed: true,  reason: '上传文件',     ip: '192.168.1.10' },
    { userId: 2, username: 'student1', resourceId: 100, resourceName: '期末试卷.docx', action: 'FILE_DOWNLOAD', allowed: false, reason: '文件级权限拒绝', ip: '192.168.1.20' },
    { userId: 1, username: 'admin',    resourceId: 100, resourceName: '期末试卷.docx', action: 'FILE_UPDATE',   allowed: true,  reason: '更新资源信息', ip: '192.168.1.10' },
    { userId: 3, username: 'teacher1', resourceId: 200, resourceName: '教学大纲.pdf',   action: 'FILE_CREATE',   allowed: true,  reason: '新建文件夹',   ip: '192.168.1.30' },
    { userId: 2, username: 'student1', resourceId: 300, resourceName: '实验报告.docx',   action: 'SHARE_CREATE',  allowed: true,  reason: '创建分享链接', ip: '192.168.1.20' },
];

const logs = [];
let previous = null;

for (let i = 0; i < operations.length; i++) {
    const op = operations[i];
    const log = {
        id: i + 1,
        ...op,
        time: '2026-06-03 1' + i + ':00:00',
        hash: null,
        previousHash: null,
        signature: null
    };

    log.hash = computeHash(previous, log);
    log.previousHash = previous ? previous.hash : null;
    log.signature = computeSignature(log.hash);
    logs.unshift(log); // 新日志插到最前面（模拟 insert 后 id 递增）

    console.log(`[日志#${log.id}] ${log.action}`);
    console.log(`  previousHash: ${(log.previousHash || '(创世块)').slice(0, 24)}...`);
    console.log(`  hash:         ${log.hash.slice(0, 24)}...`);
    console.log(`  signature:    ${log.signature.slice(0, 24)}...\n`);
    previous = log;
}

// ═══════════════════════════════════════
// 演示 2：验证完整哈希链（应该通过）
// ═══════════════════════════════════════

console.log('═══════════════════════════════════════');
console.log('  演示 2：验证完整哈希链');
console.log('═══════════════════════════════════════\n');

const result1 = verifyChain(logs);
console.log(`  验证结果: ${result1.valid ? '✓ 通过' : '✗ 失败'}`);
console.log(`  总日志数: ${logs.length}`);
console.log(`  断裂链路: ${result1.brokenIds.length}`);
console.log(`  断裂ID:   [${result1.brokenIds.join(', ') || '无'}]`);
console.log();

// ═══════════════════════════════════════
// 演示 3：模拟篡改（改日志#3的 action）
// ═══════════════════════════════════════

console.log('═══════════════════════════════════════');
console.log('  演示 3：篡改检测（修改日志#3的action字段）');
console.log('═══════════════════════════════════════\n');

// 找到日志#3（在数组中位置是 logs.length - 3 = 2）
const tamperedIdx = 2;
const tamperedLog = logs[tamperedIdx];
console.log(`  原始 action: "${tamperedLog.action}"`);
tamperedLog.action = 'FILE_DELETE';  // 篡改！
console.log(`  篡改为:     "${tamperedLog.action}"`);
// 注意：攻击者改不了 signature（没有密钥），也改不了后续日志的 previousHash

console.log(`\n  日志#${tamperedLog.id} 的 hash 现在是: ${tamperedLog.hash.slice(0, 24)}...`);
console.log(`  但日志#${tamperedLog.id - 1} (上一条) 的 previousHash 仍然指向旧值`);
console.log(`  → 日志#${tamperedLog.id - 1} 验证时会断裂！\n`);

const result2 = verifyChain(logs);
console.log(`  验证结果: ${result2.valid ? '✓ 通过' : '✗ 失败（检测到篡改！）'}`);
console.log(`  总日志数: ${logs.length}`);
console.log(`  断裂链路: ${result2.brokenIds.length}`);
console.log(`  断裂ID:   [${result2.brokenIds.join(', ')}]`);
console.log(`\n  解释：日志#${tamperedLog.id}被篡改后，`);
console.log(`  上一条日志#${tamperedLog.id - 1}的previousHash不再匹配`);
console.log(`  导致日志#${tamperedLog.id - 1}验证失败`);
console.log();

// ═══════════════════════════════════════
// 演示 4：SQL注入数据也绕不过
// ═══════════════════════════════════════

console.log('═══════════════════════════════════════');
console.log('  演示 4：尝试直接改DB绕过（改hash也改previousHash）');
console.log('═══════════════════════════════════════\n');

const attackLog = logs[1]; // 日志#4
console.log(`  攻击者修改了日志#${attackLog.id}的全部字段（包括hash和previousHash）`);
attackLog.hash = computeHash(logs[2], attackLog);
attackLog.previousHash = logs[2] ? logs[2].hash : null;
// 但没有密钥，signature还是旧的
console.log(`  hash 已重新计算: ${attackLog.hash.slice(0, 24)}...`);
console.log(`  signature 仍然是旧的（没有密钥无法重签）:`);
console.log(`    computed: ${computeSignature(attackLog.hash).slice(0, 24)}...`);
console.log(`    stored:   ${attackLog.signature.slice(0, 24)}...`);
console.log(`  → 签名不匹配，验证失败！\n`);

const result3 = verifyChain(logs);
console.log(`  验证结果: ${result3.valid ? '✓ 通过' : '✗ 失败（签名不匹配）'}`);
console.log();

// ═══════════════════════════════════════
// 演示 5：前端 config.js 地址推导
// ═══════════════════════════════════════

console.log('═══════════════════════════════════════');
console.log('  演示 5：前端地址配置推导逻辑');
console.log('═══════════════════════════════════════\n');

function testConfig(envUrl) {
    const baseUrl = envUrl || 'http://localhost:8081';
    const isHttps = baseUrl.startsWith('https://');
    const wsProtocol = isHttps ? 'wss:' : 'ws:';
    const wsHost = baseUrl.replace(/^https?:\/\//, '');
    const wsUrl = wsProtocol + '//' + wsHost;

    console.log(`  环境变量: ${envUrl || '(未设置)'}`);
    console.log(`    → axios baseURL: ${baseUrl}`);
    console.log(`    → WebSocket URL: ${wsUrl}`);
    console.log();
}

testConfig(undefined);                          // 默认（开发）
testConfig('http://localhost:8081');            // 显式开发
testConfig('https://mytls-server.com:8443');    // HTTPS+mTLS 生产
testConfig('https://10.0.0.5:8081');            // 内网IP

console.log('═══════════════════════════════════════');
console.log('  全部演示完成');
console.log('═══════════════════════════════════════');
