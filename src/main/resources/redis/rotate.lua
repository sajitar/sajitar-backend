-- Troca o refresh vigente pelo par novo em uma única passagem atômica.
--
-- Tombstone dentro da graça devolve as claims do par sucessor (retry de cliente
-- não derruba a sessão); fora da graça é reuso: apaga a sessão inteira. Sem
-- tombstone, a troca só ocorre se o jti apresentado ainda for o refresh vigente
-- da sessão, então dois pedidos simultâneos nunca rotacionam o mesmo refresh.
--
-- ARGV: 1 presentedRefreshId, 2 nowMs, 3 graceMs,
--       4 sessionId (ausente quando não há par candidato),
--       5 profileId candidato,
--       6 accessId, 7 accessIat, 8 accessExp, 9 accessTtlMs,
--       10 refreshId, 11 refreshIat, 12 refreshExp, 13 refreshTtlMs,
--       14 sessionTtlMs, 15 tombTtlMs,
--       16 clientName, 17 clientOs, 18 clientDevice (vazios apagam o client)
-- Retorno: 'rotated' | 'replayed|sessionId|profileId|accessId|iat|exp|refreshId|iat|exp' | 'invalid'

local presented = ARGV[1]
local now = tonumber(ARGV[2])
local grace = tonumber(ARGV[3])
local tombKey = 'tomb:' .. presented

local function wipe(id)
    local keyOfSession = 'session:' .. id
    for _, tokenId in ipairs(redis.call('SMEMBERS', keyOfSession .. ':tokens')) do
        redis.call('DEL', 'token:' .. tokenId)
    end
    for _, tombId in ipairs(redis.call('SMEMBERS', keyOfSession .. ':tombs')) do
        redis.call('DEL', 'tomb:' .. tombId)
    end
    local owner = redis.call('HGET', keyOfSession, 'profileId')
    if owner then
        redis.call('ZREM', 'profile:' .. owner .. ':sessions', id)
    end
    redis.call('DEL', keyOfSession, keyOfSession .. ':tokens', keyOfSession .. ':tombs')
end

local tomb = redis.call('HMGET', tombKey,
    'sessionId', 'rotatedAt', 'accessId', 'accessIat', 'accessExp', 'refreshId', 'refreshIat', 'refreshExp', 'profileId')
if tomb[1] then
    if now - tonumber(tomb[2]) < grace then
        if not tomb[9] then
            return 'invalid'
        end
        local sessionProfile = redis.call('HGET', 'session:' .. tomb[1], 'profileId')
        if sessionProfile ~= tomb[9] then
            return 'invalid'
        end
        return table.concat({
            'replayed', tomb[1], tomb[9], tomb[3], tomb[4], tomb[5], tomb[6], tomb[7], tomb[8]
        }, '|')
    end
    wipe(tomb[1])
    return 'invalid'
end

local sessionId = ARGV[4]
if not sessionId or sessionId == '' then
    return 'invalid'
end

local sessionKey = 'session:' .. sessionId
local session = redis.call('HMGET', sessionKey, 'profileId', 'accessId', 'refreshId')
if not session[1] or session[3] ~= presented then
    return 'invalid'
end

local presentedProfile = redis.call('HGET', 'token:' .. presented, 'profileId')
if presentedProfile ~= session[1] or ARGV[5] ~= session[1] then
    return 'invalid'
end

local profileId = session[1]
local previousAccessId = session[2]
local accessId = ARGV[6]
local refreshId = ARGV[10]
local accessTtl = tonumber(ARGV[9])
local refreshTtl = tonumber(ARGV[13])
local sessionTtl = tonumber(ARGV[14])
local tombTtl = tonumber(ARGV[15])
local tokensKey = sessionKey .. ':tokens'
local tombsKey = sessionKey .. ':tombs'

redis.call('DEL', 'token:' .. previousAccessId, 'token:' .. presented)
redis.call('SREM', tokensKey, previousAccessId, presented)

redis.call('HSET', tombKey,
    'sessionId', sessionId, 'rotatedAt', now, 'profileId', profileId,
    'accessId', accessId, 'accessIat', ARGV[7], 'accessExp', ARGV[8],
    'refreshId', refreshId, 'refreshIat', ARGV[11], 'refreshExp', ARGV[12])
redis.call('PEXPIRE', tombKey, tombTtl)
redis.call('SADD', tombsKey, presented)
redis.call('PEXPIRE', tombsKey, tombTtl)

redis.call('HSET', 'token:' .. accessId,
    'profileId', profileId, 'use', 'ACCESS', 'sessionId', sessionId, 'linkedId', refreshId)
redis.call('PEXPIRE', 'token:' .. accessId, accessTtl)
redis.call('HSET', 'token:' .. refreshId,
    'profileId', profileId, 'use', 'REFRESH', 'sessionId', sessionId, 'linkedId', accessId)
redis.call('PEXPIRE', 'token:' .. refreshId, refreshTtl)
redis.call('SADD', tokensKey, accessId, refreshId)
redis.call('PEXPIRE', tokensKey, sessionTtl)

redis.call('HSET', sessionKey, 'accessId', accessId, 'refreshId', refreshId)
if ARGV[16] ~= '' or ARGV[17] ~= '' or ARGV[18] ~= '' then
    redis.call('HSET', sessionKey, 'clientName', ARGV[16], 'clientOs', ARGV[17], 'clientDevice', ARGV[18])
else
    redis.call('HDEL', sessionKey, 'clientName', 'clientOs', 'clientDevice')
end
redis.call('PEXPIRE', sessionKey, sessionTtl)

local indexKey = 'profile:' .. profileId .. ':sessions'
if redis.call('PTTL', indexKey) < 0 then
    redis.call('PEXPIRE', indexKey, sessionTtl)
else
    redis.call('PEXPIRE', indexKey, sessionTtl, 'GT')
end

return 'rotated'
