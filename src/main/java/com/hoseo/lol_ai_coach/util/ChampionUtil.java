package com.hoseo.lol_ai_coach.util;

import java.util.*;
import com.hoseo.lol_ai_coach.dto.ChampionDto;

public class ChampionUtil {
    
    // 챔피언 ID -> 영어 이름(Key) 매핑
    private static final Map<Integer, String> CHAMPION_ID_TO_KEY = new HashMap<>();
    
    // 챔피언 ID -> 한글 이름 매핑
    private static final Map<Integer, String> CHAMPION_ID_TO_NAME = new HashMap<>();
    
    static {
        // 주요 챔피언 20개 + 추가 챔피언들
        // 영어 Key와 한글 Name을 함께 등록
        addChampion(1, "Annie", "애니");
        addChampion(2, "Olaf", "올라프");
        addChampion(3, "Galio", "갈리오");
        addChampion(4, "TwistedFate", "트위스티드 페이트");
        addChampion(5, "XinZhao", "신 짜오");
        addChampion(6, "Urgot", "우르곳");
        addChampion(7, "Leblanc", "르블랑");
        addChampion(8, "Vladimir", "블라디미르");
        addChampion(9, "Fiddlesticks", "피들스틱");
        addChampion(10, "Kayle", "케일");
        addChampion(11, "MasterYi", "마스터 이");
        addChampion(12, "Alistar", "알리스타");
        addChampion(13, "Ryze", "라이즈");
        addChampion(14, "Sion", "사이온");
        addChampion(15, "Sivir", "시비르");
        addChampion(16, "Soraka", "소라카");
        addChampion(17, "Teemo", "티모");
        addChampion(18, "Tristana", "트리스타나");
        addChampion(19, "Warwick", "워윅");
        addChampion(20, "Nunu", "누누");
        addChampion(21, "MissFortune", "미스 포츈");
        addChampion(22, "Ashe", "애쉬");
        addChampion(23, "Tryndamere", "트린다미어");
        addChampion(24, "Jax", "잭스");
        addChampion(25, "Morgana", "모르가나");
        addChampion(26, "Zilean", "질리언");
        addChampion(27, "Singed", "신지드");
        addChampion(28, "Evelynn", "이블린");
        addChampion(29, "Twitch", "트위치");
        addChampion(30, "Karthus", "카서스");
        addChampion(31, "Chogath", "초가스");
        addChampion(32, "Amumu", "아무무");
        addChampion(33, "Rammus", "람머스");
        addChampion(34, "Anivia", "아니비아");
        addChampion(35, "Shaco", "샤코");
        addChampion(36, "DrMundo", "문도 박사");
        addChampion(37, "Sona", "소나");
        addChampion(38, "Kassadin", "카사딘");
        addChampion(39, "Irelia", "이렐리아");
        addChampion(40, "Janna", "잔나");
        addChampion(41, "Gangplank", "갱플랭크");
        addChampion(42, "Corki", "코르키");
        addChampion(43, "Karma", "카르마");
        addChampion(44, "Taric", "타릭");
        addChampion(45, "Veigar", "베이가");
        addChampion(48, "Trundle", "트런들");
        addChampion(50, "Swain", "스웨인");
        addChampion(51, "Caitlyn", "케이틀린");
        addChampion(53, "Blitzcrank", "블리츠크랭크");
        addChampion(54, "Malphite", "말파이트");
        addChampion(55, "Katarina", "카타리나");
        addChampion(56, "Nocturne", "녹턴");
        addChampion(57, "Maokai", "마오카이");
        addChampion(58, "Renekton", "레넥톤");
        addChampion(59, "JarvanIV", "자르반 4세");
        addChampion(60, "Elise", "엘리스");
        addChampion(61, "Orianna", "오리아나");
        addChampion(62, "MonkeyKing", "오공");
        addChampion(63, "Brand", "브랜드");
        addChampion(64, "LeeSin", "리 신");
        addChampion(67, "Vayne", "베인");
        addChampion(68, "Rumble", "럼블");
        addChampion(69, "Cassiopeia", "카시오페아");
        addChampion(72, "Skarner", "스카너");
        addChampion(74, "Heimerdinger", "하이머딩거");
        addChampion(75, "Nasus", "나서스");
        addChampion(76, "Nidalee", "니달리");
        addChampion(77, "Udyr", "우디르");
        addChampion(78, "Poppy", "뽀삐");
        addChampion(79, "Gragas", "그라가스");
        addChampion(80, "Pantheon", "판테온");
        addChampion(81, "Ezreal", "이즈리얼");
        addChampion(82, "Mordekaiser", "모데카이저");
        addChampion(83, "Yorick", "요릭");
        addChampion(84, "Akali", "아칼리");
        addChampion(85, "Kennen", "케넨");
        addChampion(86, "Garen", "가렌");
        addChampion(89, "Leona", "레오나");
        addChampion(90, "Malzahar", "말자하");
        addChampion(91, "Talon", "탈론");
        addChampion(92, "Riven", "리븐");
        addChampion(96, "KogMaw", "코그모");
        addChampion(98, "Shen", "쉔");
        addChampion(99, "Lux", "럭스");
        addChampion(101, "Xerath", "제라스");
        addChampion(102, "Shyvana", "쉬바나");
        addChampion(103, "Ahri", "아리");
        addChampion(104, "Graves", "그레이브즈");
        addChampion(105, "Fizz", "피즈");
        addChampion(106, "Volibear", "볼리베어");
        addChampion(107, "Rengar", "렝가");
        addChampion(110, "Varus", "바루스");
        addChampion(111, "Nautilus", "나우틸러스");
        addChampion(112, "Viktor", "빅토르");
        addChampion(113, "Sejuani", "세주아니");
        addChampion(114, "Fiora", "피오라");
        addChampion(115, "Ziggs", "직스");
        addChampion(117, "Lulu", "룰루");
        addChampion(119, "Draven", "드레이븐");
        addChampion(120, "Hecarim", "헤카림");
        addChampion(121, "Khazix", "카직스");
        addChampion(122, "Darius", "다리우스");
        addChampion(126, "Jayce", "제이스");
        addChampion(127, "Lissandra", "리산드라");
        addChampion(131, "Diana", "다이아나");
        addChampion(133, "Quinn", "퀸");
        addChampion(134, "Syndra", "신드라");
        addChampion(136, "AurelionSol", "아우렐리온 솔");
        addChampion(141, "Kayn", "케인");
        addChampion(142, "Zoe", "조이");
        addChampion(143, "Zyra", "자이라");
        addChampion(145, "Kaisa", "카이사");
        addChampion(147, "Seraphine", "세라핀");
        addChampion(150, "Gnar", "나르");
        addChampion(154, "Zac", "자크");
        addChampion(157, "Yasuo", "야스오");
        addChampion(161, "Velkoz", "벨코즈");
        addChampion(163, "Taliyah", "탈리야");
        addChampion(164, "Camille", "카밀");
        addChampion(166, "Akshan", "아크샨");
        addChampion(200, "Belveth", "벨베스");
        addChampion(201, "Braum", "브라움");
        addChampion(202, "Jhin", "진");
        addChampion(203, "Kindred", "킨드레드");
        addChampion(221, "Zeri", "제리");
        addChampion(222, "Jinx", "징크스");
        addChampion(223, "TahmKench", "탐 켄치");
        addChampion(234, "Viego", "비에고");
        addChampion(235, "Senna", "세나");
        addChampion(236, "Lucian", "루시안");
        addChampion(238, "Zed", "제드");
        addChampion(240, "Kled", "클레드");
        addChampion(245, "Ekko", "에코");
        addChampion(246, "Qiyana", "키아나");
        addChampion(254, "Vi", "바이");
        addChampion(266, "Aatrox", "아트록스");
        addChampion(267, "Nami", "나미");
        addChampion(268, "Azir", "아지르");
        addChampion(350, "Yuumi", "유미");
        addChampion(360, "Samira", "사미라");
        addChampion(412, "Thresh", "쓰레쉬");
        addChampion(420, "Illaoi", "일라오이");
        addChampion(421, "RekSai", "렉사이");
        addChampion(427, "Ivern", "아이번");
        addChampion(429, "Kalista", "칼리스타");
        addChampion(432, "Bard", "바드");
        addChampion(497, "Rakan", "라칸");
        addChampion(498, "Xayah", "자야");
        addChampion(516, "Ornn", "오른");
        addChampion(517, "Sylas", "사일러스");
        addChampion(518, "Neeko", "니코");
        addChampion(523, "Aphelios", "아펠리오스");
        addChampion(526, "Rell", "렐");
        addChampion(555, "Pyke", "파이크");
        addChampion(711, "Vex", "벡스");
        addChampion(777, "Yone", "요네");
        addChampion(875, "Sett", "세트");
        addChampion(876, "Lillia", "릴리아");
        addChampion(887, "Gwen", "그웬");
        addChampion(888, "Renata", "레나타 글라스크");
        addChampion(895, "KSante", "크산테");
        addChampion(897, "Milio", "밀리오");
        addChampion(902, "Naafiri", "나피리");
        addChampion(950, "Hwei", "흐웨이");
        addChampion(901, "Smolder", "스몰더");
    }
    
    /**
     * 챔피언 정보를 등록하는 헬퍼 메서드
     */
    private static void addChampion(int id, String key, String name) {
        CHAMPION_ID_TO_KEY.put(id, key);
        CHAMPION_ID_TO_NAME.put(id, name);
    }
    
    /**
     * 챔피언 ID로 영어 이름(Key)을 가져옵니다.
     * 예: 103 -> "Ahri", 23 -> "Tryndamere"
     * 없는 ID는 기본값 "Aatrox" 반환 (에러 방지)
     */
    public static String getChampionKey(Integer championId) {
        if (championId == null) {
            return "Aatrox"; // 기본값
        }
        return CHAMPION_ID_TO_KEY.getOrDefault(championId, "Aatrox"); // 기본값으로 Aatrox 사용
    }
    
    /**
     * int 타입 오버로드
     */
    public static String getChampionKey(int championId) {
        return getChampionKey(Integer.valueOf(championId));
    }
    
    /**
     * 챔피언 ID로 한글 이름을 가져옵니다.
     * 예: 103 -> "아리"
     */
    public static String getChampionName(Integer championId) {
        return CHAMPION_ID_TO_NAME.getOrDefault(championId, "알 수 없음");
    }
    
    /**
     * 챔피언 영어 이름(Key)으로 ID를 가져옵니다.
     */
    public static Integer getChampionIdByKey(String championKey) {
        return CHAMPION_ID_TO_KEY.entrySet().stream()
            .filter(entry -> entry.getValue().equalsIgnoreCase(championKey))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 챔피언 한글 이름으로 ID를 가져옵니다.
     */
    public static Integer getChampionIdByName(String championName) {
        return CHAMPION_ID_TO_NAME.entrySet().stream()
            .filter(entry -> entry.getValue().equals(championName))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 모든 챔피언 ID-영어 Key 매핑을 반환합니다.
     */
    public static Map<Integer, String> getAllChampions() {
        return new HashMap<>(CHAMPION_ID_TO_KEY);
    }
    
    /**
     * 모든 챔피언의 DTO 리스트를 반환합니다.
     * 주요 챔피언 100개 이상 포함
     */
    public static List<ChampionDto> getAllChampionsDto() {
        List<ChampionDto> championList = new ArrayList<>();
        
        for (Map.Entry<Integer, String> entry : CHAMPION_ID_TO_KEY.entrySet()) {
            Integer id = entry.getKey();
            String key = entry.getValue();
            String name = CHAMPION_ID_TO_NAME.getOrDefault(id, "알 수 없음");
            championList.add(new ChampionDto(id, key, name));
        }
        
        // ID 순서로 정렬
        championList.sort(Comparator.comparing(ChampionDto::getId));
        
        return championList;
    }
    
    /**
     * 챔피언 이미지 URL을 생성합니다 (영어 Key 사용).
     */
    public static String getChampionImageUrl(Integer championId) {
        String championKey = getChampionKey(championId);
        return "https://ddragon.leagueoflegends.com/cdn/14.23.1/img/champion/" + championKey + ".png";
    }
}

