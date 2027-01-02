// 단어의 뜻과 철자. 그림과 소리 파일 이름은 원본 그대로 쓰고, 화면에 보이는 것만 여기서 정한다.
export const MEANING = {
  GRAPE: '포도', BANANA: '바나나', ORANGE: '오렌지', MELON: '멜론', WATERMELON: '수박', PEACH: '복숭아', STRAWBERRY: '딸기',
  CHERRY: '체리', MANGO: '망고', PEAR: '배', KIWI: '키위', LEMON: '레몬', PINEAPPLE: '파인애플',
  BLACK: '검은색', BLUE: '파란색', BROWN: '갈색', COLOR: '색깔', GRAY: '회색', GREEN: '초록색', PINK: '분홍색', PURPLE: '보라색',
  RED: '빨간색', WHITE: '흰색', YELLOW: '노란색',
  ANIMAL: '동물', BEAR: '곰', CAT: '고양이', CHICKEN: '닭', COW: '소', DOG: '개', ELEPHANT: '코끼리', FOX: '여우', HIPPOPOTAMUS: '하마',
  HORSE: '말', LION: '사자', MONKEY: '원숭이', PIG: '돼지', RABBIT: '토끼', RACCOONS: '너구리들', RAT: '쥐', RHINOCEROS: '코뿔소',
  SHEEP: '양', SNAKE: '뱀', TIGER: '호랑이', WOLF: '늑대',
  BAG: '가방', BELT: '허리띠', CLOCK: '시계', COURT: '코트', DRESSES: '드레스들', EARRING: '귀걸이', GLASSES: '안경', HAT: '모자',
  JACKET: '재킷', JEANS: '청바지', NECKLACE: '목걸이', PANTS: '바지', RING: '반지', SCARF: '목도리', SHOES: '신발', SKIRT: '치마',
  SOCKS: '양말', TSHIRT: '티셔츠', WALLET: '지갑',
};
// 원본의 철자 실수: 옷 이름인데 파일이 COURT(법정, 경기장)로 되어 있다
const SPELLING = { COURT: 'COAT' };
export const spell = word => SPELLING[word] || word;
